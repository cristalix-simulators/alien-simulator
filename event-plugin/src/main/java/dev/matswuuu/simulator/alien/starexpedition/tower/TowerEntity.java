package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Slime;

/**
 * The physical tower: a stationary, damageable objective wearing a Bedrock model.
 *
 * <p>Modelled on {@code HydraEntity}. The duplication is deliberate — extracting a shared base
 * would put the shipped galactic-boss event in the blast radius of this feature for no functional
 * gain. Merging the two is a worthwhile follow-up.
 *
 * <p>A {@code Slime} is used rather than a zombie because {@code Entity#setSize} is {@code final}
 * on {@code EntityZombie}, so a zombie's hitbox cannot be resized at all.
 */
@Getter
public class TowerEntity {

    private final LivingEntity entity;

    private TowerEntity(LivingEntity entity) {
        this.entity = entity;
    }

    /**
     * Spawns the tower at {@code location}, invulnerable and at full health.
     *
     * @param config   the tower tuning
     * @param location where to place it
     * @return the spawned tower
     * @throws IllegalStateException if the configured entity type is not a living entity
     */
    public static TowerEntity spawn(TowerConfig config, Location location) {
        Entity spawned = location.getWorld().spawnEntity(location, config.getEntityType());
        if (!(spawned instanceof LivingEntity living)) {
            spawned.remove();
            throw new IllegalStateException(
                    "Tower entity type must be a living entity: " + config.getEntityType());
        }

        // ORDER MATTERS. EntitySlime.setSize writes maxHealth = size * size and
        // movementSpeed = 0.2 + 0.1 * size, so it has to run before the health attributes are
        // applied below, or the configured maxHealth is silently discarded.
        if (living instanceof Slime slime) {
            slime.setSize(Math.max(1, config.getHitboxSize()));
        }

        living.setAI(false);
        living.setRemoveWhenFarAway(false);
        living.setSilent(true);
        living.setFallDistance(0);

        living.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(config.getMaxHealth());
        living.setHealth(config.getMaxHealth());

        // The spawn animation window is the reason the tower cannot be hit while it arrives.
        living.setInvulnerable(true);

        ModelDisplayUtils.applyModel(living, config.getModelDisplay());
        return new TowerEntity(living);
    }

    /**
     * Ends the invulnerable arrival window.
     */
    public void allowDamage() {
        entity.setInvulnerable(false);
    }

    public boolean isAlive() {
        return !entity.isDead() && entity.isValid() && entity.getHealth() > 0;
    }

    public double getMaxHealth() {
        return entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
    }

    public double getHealthFraction() {
        double max = getMaxHealth();
        return max <= 0 ? 0 : Math.clamp(entity.getHealth() / max, 0, 1);
    }

    public void damage(double amount) {
        if (!isAlive() || amount <= 0) {
            return;
        }
        entity.damage(amount);
    }

    public void remove() {
        entity.remove();
    }

}
