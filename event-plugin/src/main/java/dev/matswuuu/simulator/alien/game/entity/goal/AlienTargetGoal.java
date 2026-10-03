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
 *   <li>{@code PathfinderGoalNearestAttackableTarget} and {@code PathfinderGoalHurtByTarget} both
 *       claim mutex bit 1. Not through {@code setMutexBits}, but through its obfuscated alias
 *       {@code PathfinderGoal.a(int)}, whose bytecode is byte-identical to
 *       {@code setMutexBits(int)} — both write field {@code a}. Each vanilla constructor therefore
 *       executes {@code this.a(1)}.</li>
 *   <li>{@code PathfinderGoalSelector.a(item, item2)} tests {@code (h() & h()) == 0} — a mutex
 *       test. {@code PathfinderGoalSelector.b(item)} is the priority-aware admission test, and for
 *       a candidate whose priority is not strictly better than the running goal it falls through to
 *       that pairwise mutex test, so colliding bits are rejected there. (Its one earlier check is
 *       {@code PathfinderGoalSelector.b(int)}, {@code (g & mask) > 0}, so {@code g} is a
 *       suppression mask rather than a summary of what is running. Enumerating every writer of it in
 *       this fork — the only entry points are {@code c(int)}, {@code d(int)} and
 *       {@code a(int, boolean)}, the last delegating to the first two — leaves exactly two external
 *       writers: the leash branch of {@code EntityCreature.cZ()}, and the mount checks in
 *       {@code EntityInsentient.B_()}, which rewrite bits 1, 2 and 4 on every fifth tick —
 *       {@code B_()} returns early unless {@code ticksLived % 5 == 0}. Every one of them passes
 *       {@code goalSelector}, so nothing ever writes {@code targetSelector.g}: it stays
 *       {@code 0} there and the check can never exclude anything for a target goal. That is also
 *       why the leash's own {@code g |= 1} does not stick — the mount check clears bit 1 again on
 *       the next fifth tick for any mob not riding an {@code EntityInsentient}.)</li>
 *   <li>{@code PathfinderGoalTarget.b()} — the continuation predicate — ends in
 *       {@code setGoalTarget(...)}. The selector calls {@code b()} on every running goal every
 *       tick, so a surviving vanilla goal re-asserts itself as the target forever.</li>
 * </ul>
 *
 * <p>Leaving either vanilla goal installed alongside a tower goal therefore fails <em>silently</em>:
 * the aliens never touch the tower and nothing is logged.
 *
 * <p>Note for the next reader: {@code javap} prints the setter as {@code a:(I)V}, never as
 * {@code setMutexBits}. Grepping disassembly for {@code setMutexBits} therefore returns zero hits
 * for <em>every</em> class in the jar, including ones that do set a mask. Read the constructor
 * bytecode instead; that is what establishes the bit-1 claim this class relies on.
 *
 * <p>This goal claims the same bit 1 in its constructor, which makes it mutually exclusive with
 * both vanilla target goals by construction. {@code clear()} remains a second line of defence:
 * exclusivity alone cannot stop a vanilla goal from competing once it is already running.
 *
 * <p>It still deliberately does not claim {@link AlienGoal#FREE_MUTEX_BIT}: that bit exists so
 * ability goals can run alongside the shared movement set on {@code goalSelector}, and a target
 * goal has no business sharing a bit with the movement set.
 *
 * <p>This goal also owns the whole lifetime of the mob's target. It does not extend
 * {@code PathfinderGoalTarget}, so it does not inherit that class's clearing behaviour in
 * {@code d()}, and {@link #onTaskReset()} is therefore mandatory rather than optional — see the
 * override for what goes wrong without it.
 *
 * <p>It implements {@link AlienDamageListener} itself so that retaliation state lives next to the
 * logic that consumes it.
 */
public class AlienTargetGoal extends AlienGoal implements AlienDamageListener {

    /**
     * How long a mob keeps chasing the player who last hit it, in ticks. At the server's 20 ticks
     * per second this is five seconds: long enough for a player to peel a mob off the tower by
     * trading hits, short enough that the mob returns to the objective instead of following one
     * player across the map.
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
        // Bit 1 is the bit both vanilla target goals claim, so claiming it makes this goal mutually
        // exclusive with PathfinderGoalNearestAttackableTarget and PathfinderGoalHurtByTarget.
        // PathfinderGoalSelector.b(item) reaches its pairwise mutex test a(item, item2) for any
        // candidate that is not strictly better than the running goal, and 1 & 1 != 0 there, so the
        // two can never run together whichever one holds the better priority. Deliberately not
        // FREE_MUTEX_BIT (8) — see the class Javadoc.
        setMutexBits(1);
    }

    @Override
    public void onAlienDamaged(AbstractEntity alien, EntityHuman attacker) {
        this.retaliateAgainst = attacker;
        this.retaliationTicksLeft = RETALIATION_TICKS;
    }

    @Override
    public boolean shouldStart() {
        // Decrementing here rather than in updateTask() is deliberate: shouldStart() is reached
        // every tick for a running goal, via PathfinderGoal.b() on both branches of
        // PathfinderGoalSelector.a() — the running-set loop when e % f != 0, the registered-set
        // loop when it is 0 — so the retaliation window cannot get stuck open whichever branch the
        // current tick takes, and it ticks down whether or not this goal is the one being ticked.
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

    /**
     * Releases the mob's target when this goal stops running.
     *
     * <p>Mandatory rather than tidy-up. Vanilla {@code PathfinderGoalTarget.d()} does this for its
     * subclasses, but this class extends {@link AlienGoal} instead, so nothing else clears the
     * target — not {@link #applyTarget()}, which returns early when there is nothing desired, and
     * not the selector, which only resets goals it still has registered. The state that is actually
     * defined in tower defense is "the tower falls": the supplier starts returning {@code null},
     * {@link #shouldStart()} goes false, the selector resets the goal — and without this override
     * {@code mob.getGoalTarget()} keeps pointing at the removed tower.
     *
     * <p>{@link MagmaBruteFireGoal} is the one consumer that tests {@code getGoalTarget() != null}
     * without also testing {@code isAlive()}, so every {@code MagmaBrute} would keep igniting the
     * tower's last-known coordinates for the rest of the round: player-visible, damage-dealing, and
     * logged as nothing. Mirrors {@code PathfinderGoalTarget.d()}, which clears with the same
     * reason and the same {@code fireEvent} value.
     */
    @Override
    public void onTaskReset() {
        mob.setGoalTarget(null, EntityTargetEvent.TargetReason.FORGOT_TARGET, true);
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
