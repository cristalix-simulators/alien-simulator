package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import dev.matswuuu.simulator.alien.game.entity.hook.Stealable;
import dev.matswuuu.simulator.alien.game.entity.mobs.EggThief;
import org.bukkit.Location;

import java.util.Optional;

/**
 * The hunt phase of {@link EggThief}: find a stealable through the host and walk to it.
 *
 * <p>The goal is deliberately inert unless there is something to steal. {@link #shouldStart()}
 * asks the host, and a {@code null} {@link dev.matswuuu.simulator.alien.game.entity.hook.StealableProvider}
 * — the normal state for an event with no eggs — yields an empty answer, so the thief falls back to
 * the wander goal instead of throwing every tick.
 *
 * <p>The located stealable is kept in {@link #target} for the life of the approach, and dropped
 * the moment the item is taken. It is not re-checked every tick: every
 * {@link #REVALIDATE_INTERVAL_TICKS} ticks {@link #updateTask()} asks the host once more and drops
 * the cached target when the host no longer offers the same thing. That is what stops two thieves
 * chasing one handle — the loser walks to a stale coordinate for at most one interval, then moves
 * on to whatever the host still has — and it is the only revalidation there is, so it is paced
 * rather than per-tick.
 *
 * <h2>Host call rate</h2>
 * A cached target costs no host calls at all; the revalidation in {@link #updateTask()} is the only
 * one made while the goal runs, one call per {@link #REVALIDATE_INTERVAL_TICKS} ticks. With nothing
 * cached, {@link #shouldStart()} asks the host instead, and the selector only evaluates a goal that
 * is not running on its every-third-tick start pass — so a thief with no egg to chase costs one call
 * every three ticks. {@link EggThief#locateStealable(double)} contains and reports a throwing host,
 * so neither rate can stall a server tick.
 *
 * <h2>Navigation</h2>
 * Movement goes through the mob's own {@code navigation} field, whose type is
 * {@code NavigationAbstract}: {@code a(double x, double y, double z, double speed)} is the vanilla
 * "try to move to this point" call. Verified against {@code diamondpaper-1.5.4.jar}.
 * Note that {@code m()} is a no-op returning {@code void} in this fork, <em>not</em> the
 * "is the path finished" check; {@code o()} is the useful one ({@code path == null || path is at
 * its end}) and is left to the navigation itself, which recomputes while the goal runs.
 *
 * <h2>Mutex bit</h2>
 * Bit 1, shared with {@link FleeGoal} and with the wander goal {@link EggThief} installs, so the
 * thief only ever has one goal driving its navigation. The two phase goals are gated on the thief's
 * state, so they already exclude each other; the shared bit is what keeps a third movement goal off
 * the navigator while either of them runs.
 *
 * <p>Note the asymmetry before moving a phase goal to a bit of its own: the selector applies the
 * mutex test to the goal trying to <em>start</em>, not to the one already running, so a phase goal
 * is admitted even while the wander holds bit 1 and then evicts it — a strictly better priority is
 * admitted outright when {@code PathfinderGoal.isInterrupting()} is {@code true}. On a bit of its
 * own the theft goal and the wander would instead both be running, each issuing a path request on
 * every tick they cared about, and the thief would walk in two directions at once.
 */
public class EggTheftGoal extends AlienGoal {

    /**
     * Path speed multiplier handed to navigation. One means "full movement speed", which is what
     * the chase should use — the speed boost only starts once the item is actually taken.
     */
    private static final double PATH_SPEED = 1.0D;

    /**
     * Ticks between two host checks that the cached target is still on offer. 40 ticks is two
     * seconds: long enough that a chase is not interrupted by a host round trip every tick, short
     * enough that a thief whose egg was taken by another thief moves on before players can tell.
     */
    private static final int REVALIDATE_INTERVAL_TICKS = 40;

    /**
     * Slack, in blocks, allowed when a host hands out a fresh {@link Stealable} object for the same
     * place on every call. Hosts are free to build a new instance per call, and comparing
     * {@link Location} instances with {@code equals} would report a difference on that alone.
     */
    private static final double SAME_LOCATION_EPSILON = 1.0E-3D;

    private final EggThief thief;
    private final double searchRadius;

    /**
     * The stealable currently being walked towards, or {@code null} when there is none.
     */
    private Stealable target;

    /**
     * Ticks left before the host is asked whether {@link #target} is still on offer.
     */
    private int ticksUntilRevalidate;

    /**
     * @param thief       the mob this goal drives
     * @param searchRadius radius, in blocks, to search for a stealable in
     */
    public EggTheftGoal(EggThief thief, double searchRadius) {
        this.thief = thief;
        this.searchRadius = searchRadius;
        setMutexBits(1);
    }

    @Override
    public boolean shouldStart() {
        if (this.thief == null || !this.thief.isAlive()) {
            return false;
        }
        return this.thief.getState() == EggThief.State.HUNTING && resolveTarget() != null;
    }

    @Override
    public void startExecuting() {
        // The target is resolved in shouldStart(), which the selector calls immediately before
        // startExecuting(), so there is nothing to resolve here. What is worth doing is arming
        // the revalidation clock, so the first host re-check is a full interval into the chase
        // rather than on the tick the goal starts.
        this.ticksUntilRevalidate = REVALIDATE_INTERVAL_TICKS;
    }

    @Override
    public void updateTask() {
        if (--this.ticksUntilRevalidate <= 0) {
            this.ticksUntilRevalidate = REVALIDATE_INTERVAL_TICKS;
            revalidateTarget();
        }

        Stealable current = resolveTarget();
        if (current == null) {
            return;
        }

        Location location = current.getLocation();
        if (location == null) {
            // A host that offers a steerable thing with nowhere to walk to. Drop it rather than
            // pathing to 0,0,0.
            this.target = null;
            return;
        }

        double x = location.getX();
        double y = location.getY();
        double z = location.getZ();
        double reach = EggThief.STEAL_REACH;

        if (this.thief.getDistanceSq(x, y, z) <= reach * reach) {
            this.target = null;
            this.thief.completeTheft(current);
            return;
        }

        this.thief.navigation.a(x, y, z, PATH_SPEED);
    }

    @Override
    public void onTaskReset() {
        // The target is kept across a reset: a momentary loss of the goal — the mob was
        // interrupted, or the wander goal took mutex bit 1 for a tick — should not make it forget
        // the item it was after. It is cleared when the item is taken, which is also what empties
        // it before the mob leaves the hunt phase, and whenever the revalidation finds the host no
        // longer offering it.
    }

    /**
     * @return the stealable to walk towards, resolving one from the host if needed
     */
    private Stealable resolveTarget() {
        if (this.target == null) {
            Optional<Stealable> found = this.thief.locateStealable(this.searchRadius);
            this.target = found.orElse(null);
        }
        return this.target;
    }

    /**
     * Asks the host what it is offering now and drops the cached target when the answer is a
     * different thing. Called from {@link #updateTask()} on the slow interval rather than from
     * {@link #shouldStart()}, so a chase in progress pays one host call every
     * {@link #REVALIDATE_INTERVAL_TICKS} ticks.
     *
     * <p>Dropping the target rather than swapping it in leaves the choice to
     * {@link #resolveTarget()}, which asks the host again immediately: the host decides which
     * stealable is nearest, and this goal has no opinion.
     */
    private void revalidateTarget() {
        if (this.target == null) {
            return;
        }
        Optional<Stealable> found = this.thief.locateStealable(this.searchRadius);
        if (isSameThing(found.orElse(null), this.target)) {
            return;
        }
        this.target = null;
    }

    /**
     * Compares two stealables by identity of what they stand for, not by object identity: a host
     * may build a new {@link Stealable} for the same egg on every call. The handle is the host's
     * own reference to the egg, so it decides when there is one; without a handle the location is
     * the only identity there is.
     *
     * @param left  one stealable, possibly {@code null}
     * @param right the other stealable, possibly {@code null}
     * @return whether both stand for the same thing
     */
    private static boolean isSameThing(Stealable left, Stealable right) {
        if (left == right) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }

        Object leftHandle = left.getHandle();
        Object rightHandle = right.getHandle();
        if (leftHandle != null || rightHandle != null) {
            return leftHandle != null && leftHandle.equals(rightHandle);
        }
        return isSamePlace(left.getLocation(), right.getLocation());
    }

    /**
     * @param left  one location, possibly {@code null}
     * @param right the other location, possibly {@code null}
     * @return whether both are within {@link #SAME_LOCATION_EPSILON} of each other in the same
     *         world
     */
    private static boolean isSamePlace(Location left, Location right) {
        if (left == null || right == null) {
            return false;
        }
        if (left.getWorld() != null && right.getWorld() != null && left.getWorld() != right.getWorld()) {
            return false;
        }
        return Math.abs(left.getX() - right.getX()) <= SAME_LOCATION_EPSILON
                && Math.abs(left.getY() - right.getY()) <= SAME_LOCATION_EPSILON
                && Math.abs(left.getZ() - right.getZ()) <= SAME_LOCATION_EPSILON;
    }

}
