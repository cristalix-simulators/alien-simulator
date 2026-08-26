package dev.matswuuu.simulator.alien.galacticboss.hydra;

import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Slime;
import org.bukkit.util.Vector;

public class HydraEntity {

    @Getter
    private final LivingEntity entity;
    private final HydraConfig config;

    private HydraEntity(LivingEntity entity, HydraConfig config) {
        this.entity = entity;
        this.config = config;
    }

    public static HydraEntity spawn(HydraConfig config, Location location) {
        Entity spawned = location.getWorld().spawnEntity(location, config.getEntityType());
        if (!(spawned instanceof LivingEntity living)) {
            spawned.remove();
            throw new IllegalStateException("Hydra entity type must be a living entity: " + config.getEntityType());
        }
        if (living instanceof Slime slime) {
            slime.setSize(Math.max(1, config.getHitboxSize()));
        }
        living.setAI(false);
        living.setRemoveWhenFarAway(false);
        living.setSilent(true);
        living.setFallDistance(0);
        living.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(config.getMaxHealth());
        living.setHealth(config.getMaxHealth());
        living.setInvulnerable(true);

        EntityModelDisplay display = config.getModelDisplay().copy();
        display.setAnimation(config.getSpawnAnimation());
        ModelDisplayUtils.applyModel(living, display);
        return new HydraEntity(living, config);
    }

    public void allowDamage() {
        entity.setInvulnerable(false);
    }

    public void finishSpawn() {
        ModelDisplayUtils.applyModel(entity, config.getModelDisplay());
    }

    public Location getLocation() {
        return entity.getLocation();
    }

    public Location getHeadLocation(Vector offset) {
        Location base = entity.getLocation();
        Vector local = offset.clone();
        double yawRad = Math.toRadians(base.getYaw());
        double cos = Math.cos(yawRad);
        double sin = Math.sin(yawRad);
        double x = local.getX() * cos + local.getZ() * sin;
        double z = -local.getX() * sin + local.getZ() * cos;
        return base.clone().add(new Vector(x, local.getY(), z));
    }

    public double getMaxHealth() {
        return entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
    }

    public double getHealthFraction() {
        double max = getMaxHealth();
        return max <= 0 ? 0 : Math.clamp(entity.getHealth() / max, 0, 1);
    }

    public boolean isAlive() {
        return !entity.isDead() && entity.isValid() && entity.getHealth() > 0;
    }

    public void damage(double amount) {
        if (!isAlive() || amount <= 0) return;
        entity.damage(amount);
    }

    public void remove() {
        entity.remove();
    }

}
