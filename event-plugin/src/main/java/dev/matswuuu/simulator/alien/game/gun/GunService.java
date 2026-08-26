package dev.matswuuu.simulator.alien.game.gun;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.ArenaMessageService;
import dev.matswuuu.simulator.alien.galacticboss.config.GalacticBossConfig;
import dev.matswuuu.simulator.alien.game.gun.config.GunConfig;
import dev.matswuuu.simulator.alien.game.gun.config.GunDefinition;
import dev.matswuuu.simulator.alien.gun.GunShootPayload;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.wada.common.item.util.NbtUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class GunService {

    public interface EntityHitHandler {

        boolean onHit(Player shooter, LivingEntity target, double damage);

    }

    private static final double HITBOX_THRESHOLD = 1.0;
    private static final double OCCLUSION_STEP = 0.5;
    private final ArenaMessageService messageService;
    private final ConfigSupplier<GunConfig> gunConfig;
    private final ConfigSupplier<GalacticBossConfig> galacticBossConfig;
    private EntityHitHandler entityHitHandler;

    public GunService(ArenaMessageService messageService,
                      ConfigSupplier<GunConfig> gunConfig,
                      ConfigSupplier<GalacticBossConfig> galacticBossConfig) {
        this.messageService = messageService;
        this.gunConfig = gunConfig;
        this.galacticBossConfig = galacticBossConfig;
    }

    public void setEntityHitHandler(EntityHitHandler entityHitHandler) {
        this.entityHitHandler = entityHitHandler;
    }

    public Optional<GunDefinition> getGunDefinition(String gunId) {
        return gunConfig.get().getGuns().stream()
                .filter(gunDefinition -> gunDefinition.getId().equalsIgnoreCase(gunId))
                .findFirst();
    }

    public void shoot(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType() == Material.AIR) return;

        String gunId = NbtUtil.getNBT(item, "gunId");
        GunDefinition definition = getGunDefinition(gunId).orElse(null);
        if (definition == null) return;

        CooldownUtils.execute(
                "gun:" + definition.getId() + ":" + player.getUniqueId(),
                () -> fire(player, definition),
                definition.getCooldown().toMillis(),
                TimeUnit.MILLISECONDS
        );
    }

    private void fire(Player player, GunDefinition definition) {
        Vector direction = player.getLocation().getDirection().clone();
        if (definition.getSpread() > 0) {
            double spread = definition.getSpread();
            double angleX = Math.toRadians(ThreadLocalRandom.current().nextDouble(-spread, spread));
            double angleY = Math.toRadians(ThreadLocalRandom.current().nextDouble(-spread, spread));
            direction = rotateAroundX(direction, angleX);
            direction = rotateAroundY(direction, angleY);
        }

        launchBullet(player, definition, direction);
    }

    private Vector rotateAroundX(Vector vector, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double y = vector.getY() * cos - vector.getZ() * sin;
        double z = vector.getY() * sin + vector.getZ() * cos;
        return new Vector(vector.getX(), y, z);
    }

    private Vector rotateAroundY(Vector vector, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double x = vector.getX() * cos + vector.getZ() * sin;
        double z = -vector.getX() * sin + vector.getZ() * cos;
        return new Vector(x, vector.getY(), z);
    }

    private TraceResult traceEntity(Player player, Vector direction, double maxRange) {
        Location eyeLoc = player.getEyeLocation();
        Vector origin = eyeLoc.toVector();
        List<Entity> candidates = player.getNearbyEntities(maxRange, maxRange, maxRange);

        LivingEntity closest = null;
        double closestDist = Double.MAX_VALUE;

        for (Entity entity : candidates) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity.equals(player)) continue;

            Vector toEntity = living.getLocation().add(0, living.getHeight() / 2, 0)
                    .toVector().subtract(origin);
            double dot = toEntity.dot(direction);
            if (dot <= 0 || dot > maxRange) continue;

            Vector closestPoint = origin.clone().add(direction.clone().multiply(dot));
            Vector entityCenter = living.getLocation().add(0, living.getHeight() / 2, 0)
                    .toVector();
            double perpDist = closestPoint.distance(entityCenter);
            if (perpDist > HITBOX_THRESHOLD) continue;

            if (isPathBlocked(eyeLoc.getWorld(), origin, closestPoint)) continue;

            double dist = origin.distanceSquared(closestPoint);
            if (dist < closestDist) {
                closestDist = dist;
                closest = living;
            }
        }

        return new TraceResult(closest, closest == null ? -1 : Math.sqrt(closestDist));
    }

    /**
     * Checks whether the segment between two points is blocked by occluding blocks
     * (full opaque cubes). Glass and foliage do not stop blaster bolts.
     */
    private boolean isPathBlocked(World world, Vector from, Vector to) {
        Vector delta = to.clone().subtract(from);
        double length = delta.length();
        if (length < 1.0E-4) return false;

        int steps = (int) Math.ceil(length / OCCLUSION_STEP);
        for (int i = 1; i < steps; i++) {
            Vector point = from.clone().add(delta.clone().multiply(i / (double) steps));
            Block block = world.getBlockAt(point.getBlockX(), point.getBlockY(), point.getBlockZ());
            if (block.getType().isOccluding()) return true;
        }
        return false;
    }

    private record TraceResult(LivingEntity entity, double distance) {
    }

    private void launchBullet(Player player, GunDefinition definition, Vector direction) {
        Location eye = player.getEyeLocation();
        TraceResult trace = traceEntity(player, direction, definition.getRange());
        if (trace.entity() != null && (entityHitHandler == null
                || !entityHitHandler.onHit(player, trace.entity(), definition.getDamage()))) {
            trace.entity().damage(definition.getDamage());
        }
        GunShootPayload payload = new GunShootPayload(
                player.getUniqueId(),
                definition.getId(),
                MessageUtils.toArray(eye),
                MessageUtils.toArray(direction),
                definition.getRange(),
                definition.getProjectileSpeed(),
                trace.distance()
        );
        messageService.send(player.getWorld().getPlayers(), GunShootPayload.CHANNEL, payload);
    }

    public void giveGun(Player player) {
        String gunId = galacticBossConfig.get().getGunId();
        GunDefinition definition = getGunDefinition(gunId).orElseThrow();
        ItemStack item = definition.getItemStack().getItemStack();
        NbtUtil.setNBT(item, "gunId", definition.getId());
        player.getInventory().setItem(0, item);
    }

}
