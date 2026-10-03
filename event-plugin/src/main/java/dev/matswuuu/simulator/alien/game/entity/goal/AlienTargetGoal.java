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
 *       claim mutex bit 1. Each vanilla constructor pushes {@code 1} and calls
 *       {@code PathfinderGoal.a(int)}, whose bytecode is byte-identical to
 *       {@code setMutexBits(int)} — both write field {@code a}.</li>
 *   <li>{@code PathfinderGoalSelector.a(item, item2)} tests {@code (h() & h()) == 0} — a mutex
 *       test. {@code PathfinderGoalSelector.b(item)} is the priority-aware admission test, and it
 *       reaches that pairwise test only for a candidate that does <em>tie or lose</em> on priority:
 *       the loop compares the two priorities first and branches past the mutex test when the
 *       candidate is strictly better, admitting it on {@code running.goal.g()} instead — which is
 *       {@code PathfinderGoal.g()}, a bare delegate to {@code isInterrupting()}, hardcoded to
 *       {@code true}. So a bit-1 collision blocks a tie but does not block a strictly better
 *       candidate. (The one check that runs before priorities is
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
 * <p>Note for the next reader: {@code javap} prints <em>both</em> names here —
 * {@code public void setMutexBits(int)} and {@code public void a(int)} both appear in
 * {@code PathfinderGoal}'s member list, so grepping disassembly for either name finds it. That is
 * why the bit claims in this package are read off the constant pushed immediately before the
 * {@code a(int)} call in each goal's own constructor bytecode, rather than off a method name: the
 * name alone cannot tell you which of the two overloads a goal meant, and {@code h()} — the only
 * reader of the mask — is the {@code a} alias rather than {@code getMutexBits()}.
 *
 * <p>This goal claims the same bit 1 in its constructor. That is what excludes both vanilla target
 * goals <em>in practice</em>, and the exclusion is priority-based rather than absolute:
 * {@link HostileGoals#installTowerTargeting} installs at priority 1, which ties
 * {@code PathfinderGoalHurtByTarget} and strictly beats
 * {@code PathfinderGoalNearestAttackableTarget}, and a tie is exactly the case the pairwise mutex
 * test does decide. A strictly-better candidate would still be admitted, so this is a claim about
 * the priorities actually installed, not a guarantee from the bit alone. {@code clear()} remains a
 * second line of defence: exclusivity alone cannot stop a vanilla goal from competing once it is
 * already running.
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
     * How often, in ticks, the nearest-player scan re-runs.
     *
     * <p>{@code 10} is the vanilla {@code PathfinderGoalNearestAttackableTarget} default: its
     * three-argument constructor pushes {@code bipush 10} into the interval field, which
     * {@code shouldStart()} then spends as a per-tick {@code random.nextInt(10)} roll — vanilla
     * throttles probabilistically, this class by a plain countdown.
     *
     * <p>Note that the countdown is spent faster than one per tick. {@link #desiredTarget()} is
     * reached twice per tick — once from {@link #shouldStart()} and once from
     * {@link #updateTask()} — so a scan actually re-runs roughly every half-interval. The constant
     * is the length of the cooldown, not the observed period between scans.
     */
    private static final int PLAYER_SEARCH_INTERVAL = 10;

    private final AbstractEntity mob;
    private final Supplier<? extends EntityLiving> towerSupplier;

    private EntityHuman retaliateAgainst;
    private int retaliationTicksLeft;
    /**
     * The last successful scan's answer, held across the {@link #searchCooldown} ticks so the
     * ladder can be evaluated twice per tick without scanning twice. Without it the two evaluations
     * would interleave — {@code shouldStart()} consumes the scan tick and returns the player, then
     * {@code applyTarget()} on that same tick hits the cooldown, gets {@code null}, and returns
     * early — so rung 3 could never actually set a target.
     */
    private EntityHuman cachedPlayer;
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
        // Bit 1 is the bit both vanilla target goals claim. installTowerTargeting installs this
        // goal at priority 1, which ties PathfinderGoalHurtByTarget and strictly beats
        // PathfinderGoalNearestAttackableTarget; PathfinderGoalSelector.b(item) compares the two
        // priorities first and only reaches the pairwise mutex test a(item, item2) when the
        // candidate does not strictly win, and 1 & 1 != 0 there — so a tie is refused and neither
        // vanilla goal can start. Deliberately not FREE_MUTEX_BIT (8) — see the class Javadoc.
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
     *
     * <p>{@link #cachedPlayer} is dropped here for the same reason the target is: a goal that stops
     * running has stopped watching, and a mob that restarts against the tower should not resume
     * chasing whoever it last saw.
     */
    @Override
    public void onTaskReset() {
        cachedPlayer = null;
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
        // Same-world only, and deliberately no distance gate. The supplier is caller-supplied, so it
        // can hand back an entity from another world, which the mob must never path towards. Range,
        // though, is the mob's problem to solve: vanilla pathfinding walks a mob to a stationary
        // target from any distance, so gating the objective on follow range bought nothing and cost
        // the round — an alien spawned more than a follow range from the tower had no reason to move
        // toward it, fell through to rung 3, and (see nearestPlayer()) could not acquire a player
        // either, so it strolled at random and the tower was never attacked at all.
        if (tower != null && tower.world == mob.world) {
            return tower;
        }

        return nearestPlayer();
    }

    /**
     * The throttled nearest-player lookup: scan at most once per {@link #PLAYER_SEARCH_INTERVAL},
     * re-answering from {@link #cachedPlayer} in between.
     *
     * <p>Two rules make this safe to call twice per tick. The cooldown branch returns the cached
     * player rather than {@code null}, so the second evaluation of a tick sees the same answer the
     * first one did instead of cancelling it; and it re-validates that player, because up to half an
     * interval can pass between the scan and this call, during which the player may have died,
     * logged out or walked out of follow range. Returning a stale one would chase a player across
     * the map on the strength of a scan that is no longer true.
     */
    private EntityLiving nearestPlayer() {
        if (searchCooldown > 0) {
            searchCooldown--;
            return isStillHuntable(cachedPlayer) ? cachedPlayer : null;
        }
        searchCooldown = PLAYER_SEARCH_INTERVAL;
        cachedPlayer = scanForNearestPlayer();
        return cachedPlayer;
    }

    private EntityHuman scanForNearestPlayer() {
        double range = followRange();
        List<Entity> candidates = mob.world.getEntities(
                mob, mob.getBoundingBox().grow(range, 4.0D, range));
        EntityHuman best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity candidate : candidates) {
            if (!(candidate instanceof EntityHuman player)) {
                continue;
            }
            if (!isStillHuntable(player)) {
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

    private boolean isStillHuntable(EntityHuman player) {
        if (player == null || !player.isAlive() || player.abilities.isInvulnerable) {
            return false;
        }
        double range = followRange();
        // Entity.h(Entity) is the squared distance, verified on its bytecode, hence the squared range.
        return mob.h(player) <= range * range;
    }

    private double followRange() {
        return mob.getAttributeValue(GenericAttributes.FOLLOW_RANGE);
    }
}
