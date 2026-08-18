package dev.matswuuu.simulator.alien.game.gun;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.ArenaMessageService;
import dev.matswuuu.simulator.alien.game.gun.config.GunConfig;
import dev.matswuuu.simulator.alien.game.gun.config.GunDefinition;
import dev.matswuuu.simulator.alien.gun.GunShootPayload;
import gg.cristalix.wada.common.item.util.NbtUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class GunService {

    private static final double HITBOX_THRESHOLD = 1.0;
    private final ArenaMessageService messageService;
    private final ConfigSupplier<GunConfig> gunConfig;
    private final Map<UUID, Long> lastShot = new HashMap<>();

    public GunService(ArenaMessageService messageService, ConfigSupplier<GunConfig> gunConfig) {
        this.messageService = messageService;
        this.gunConfig = gunConfig;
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

        long now = System.currentTimeMillis();
        Long last = lastShot.get(player.getUniqueId());
        long cooldownMs = Math.round(definition.getCooldown() * 1000);
        if (last != null && cooldownMs > 0 && now - last < cooldownMs) return;
        lastShot.put(player.getUniqueId(), now);

        Vector direction = player.getLocation().getDirection().clone();
        if (definition.getSpread() > 0) {
            double spread = definition.getSpread();
            double angleX = Math.toRadians(ThreadLocalRandom.current().nextDouble(-spread, spread));
            double angleY = Math.toRadians(ThreadLocalRandom.current().nextDouble(-spread, spread));
            direction = rotateAroundX(direction, angleX);
            direction = rotateAroundY(direction, angleY);
        }

        launchBullet(player, definition, direction);

        LivingEntity target = traceEntity(player, direction, definition.getRange());
        if (target != null) {
            target.damage(definition.getDamage());
        }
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

    private LivingEntity traceEntity(Player player, Vector direction, double maxRange) {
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

            double dist = origin.distanceSquared(closestPoint);
            if (dist < closestDist) {
                closestDist = dist;
                closest = living;
            }
        }

        return closest;
    }

    private void launchBullet(Player player, GunDefinition definition, Vector direction) {
        Location eye = player.getEyeLocation();
        GunShootPayload payload = new GunShootPayload(
                player.getUniqueId(),
                definition.getId(),
                eye.getX(), eye.getY(), eye.getZ(),
                direction.getX(), direction.getY(), direction.getZ(),
                definition.getRange(),
                definition.getProjectileSpeed()
        );
        messageService.send(player.getWorld().getPlayers(), GunShootPayload.CHANNEL, payload);
    }

    public void giveGuns(Player player) {
        int slot = 0;
        for (GunDefinition definition : gunConfig.get().getGuns()) {
            if (slot > 8) break;
            ItemStack item = definition.getItemStack().getItemStack();
            NbtUtil.setNBT(item, "gunId", definition.getId());
            player.getInventory().setItem(slot++, item);
        }
    }

    public void clearCooldown(Player player) {
        lastShot.remove(player.getUniqueId());
    }

}
