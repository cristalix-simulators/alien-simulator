package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import dev.matswuuu.simulator.alien.game.entity.hook.AlienDamageListener;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.GenericAttributes;
import org.bukkit.event.entity.EntityTargetEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * The one and only target goal for tower-defense aliens.
 *
 * <p>It replaces vanilla's hurt-by-target and nearest-attackable pair outright. That is not a
 * stylistic choice — the vanilla pair cannot be worked around:
 *
 * <ul>
 *   <li>{@code PathfinderGoalNearestAttackableTarget} and {@code PathfinderGoalHurtByTarget}
 *       never call {@code setMutexBits}, so their mask is the {@code PathfinderGoal} default of
 *       {@code 0}.</li>
 *   <li>{@code PathfinderGoalSelector.a(item, item2)} tests {@code (h() & h()) == 0} — a mutex
 *       test, not a priority test. A mask of {@code 0} overlaps nothing, so neither goal can be
 *       blocked by any other goal at any priority.</li>
 *   <li>{@code PathfinderGoalTarget.b()} — the continuation predicate — ends in
 *       {@code setGoalTarget(...)}. The selector calls {@code b()} on every running goal every
 *       tick, so a surviving vanilla goal re-asserts itself as the target forever.</li>
 * </ul>
 *
 * <p>Leaving either vanilla goal installed alongside a tower goal therefore fails <em>silently</em>:
 * the aliens never touch the tower and nothing is logged.
 *
 * <p>Because this class is the only goal on {@code targetSelector}, it deliberately does not claim
 * {@link AlienGoal#FREE_MUTEX_BIT}: that bit exists so ability goals can run alongside the shared
 * movement set on {@code goalSelector}, and a lone target goal has no business sharing a bit.
 *
 * <p>It implements {@link AlienDamageListener} itself so that retaliation state lives next to the
 * logic that consumes it.
 */
public class AlienTargetGoal extends AlienGoal implements AlienDamageListener {

    /**
     * How long a mob keeps chasing the player who last hit it, in ticks. Five seconds: long enough
     * for a player to peel a mob off the tower by trading hits, short enough that the mob returns to
     * the objective instead of following one player across the map.
     */
    private static final int RETALIATION_TICKS = 100;

    /**
     * How often, in ticks, the nearest-player search runs. Matches the vanilla
     * {@code PathfinderGoalNearestAttackableTarget} default of 10.
     */
    private static final int PLAYER_SEARCH_INTERVAL = 10;

    private final AbstractEntity mob;
    private final Supplier<? extends EntityLiving> towerSupplier;

    private EntityHuman retaliateAgainst;
    private int retaliationTicksLeft;
    private int searchCooldown;

    /**
     * @param mob           the mob to steer
     * @param towerSupplier supplies the tower, or {@code null} once it has fallen. A supplier
     *                      rather than a value because the tower may not exist yet when the mob is
     *                      constructed, and must stop being a target once it is gone.
     */
    public AlienTargetGoal(AbstractEntity mob, Supplier<? extends EntityLiving> towerSupplier) {
        this.mob = mob;
        this.towerSupplier = towerSupplier;
    }

    @Override
    public void onAlienDamaged(AbstractEntity alien, EntityHuman attacker) {
        this.retaliateAgainst = attacker;
        this.retaliationTicksLeft = RETALIATION_TICKS;
    }

    @Override
    public boolean shouldStart() {
        // Decrementing here rather than in updateTask() is deliberate: shouldStart() is reached
        // every tick for a running goal via PathfinderGoal.b(), whether or not the goal is the one
        // currently being ticked, so the retaliation window cannot get stuck open.
        if (retaliationTicksLeft > 0) {
            retaliationTicksLeft--;
        }
        return desiredTarget() != null;
    }

    @Override
    public void startExecuting() {
        // Intentionally empty of state resets: shouldStart() doubles as the continuation
        // predicate, so anything seeded here would restart every time the mob blinks.
        applyTarget();
    }

    @Override
    public void updateTask() {
        applyTarget();
    }

    private void applyTarget() {
        EntityLiving desired = desiredTarget();
        if (desired == null || desired == mob.getGoalTarget()) {
            return;
        }
        mob.setGoalTarget(desired, EntityTargetEvent.TargetReason.TARGET_DIED, true);
    }

    /**
     * The ladder, in priority order: whoever hit me, then the objective, then the nearest player.
     */
    private EntityLiving desiredTarget() {
        if (retaliationTicksLeft > 0 && retaliateAgainst != null && retaliateAgainst.isAlive()) {
            return retaliateAgainst;
        }

        EntityLiving tower = towerSupplier.get();
        if (tower != null && isInRange(tower)) {
            return tower;
        }

        return nearestPlayer();
    }

    private boolean isInRange(EntityLiving candidate) {
        double range = mob.getAttributeMap().a(GenericAttributes.FOLLOW_RANGE).getValue();
        return candidate.isAlive() && mob.h(candidate) <= range * range;
    }

    private EntityLiving nearestPlayer() {
        if (searchCooldown > 0) {
            searchCooldown--;
            return null;
        }
        searchCooldown = PLAYER_SEARCH_INTERVAL;

        double range = followRange();
        List<Entity> candidates = mob.world.getEntities(
                mob, mob.getBoundingBox().grow(range, 4.0D, range));
        EntityLiving best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity candidate : candidates) {
            if (!(candidate instanceof EntityHuman player)) {
                continue;
            }
            if (!player.isAlive() || player.abilities.isInvulnerable) {
                continue;
            }
            double distance = mob.h(player);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }
        return best;
    }

    private double followRange() {
        return mob.getAttributeMap().a(GenericAttributes.FOLLOW_RANGE).getValue();
    }
}
