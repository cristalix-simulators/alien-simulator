package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import dev.matswuuu.simulator.alien.game.entity.mobs.EggThief;
import net.minecraft.server.v1_12_R1.EntityHuman;

/**
 * The carry phase of {@link EggThief}: run away from the nearest player while the countdown runs.
 *
 * <p>The destination is recomputed at most once every {@link #REPATH_INTERVAL_TICKS} ticks.
 * Re-pathing every tick would make the mob stutter, because each new request replaces the path
 * the navigator is halfway along.
 *
 * <h2>Finding the threat</h2>
 * The nearest player is found by scanning {@code World.players} — a {@code Set<EntityHuman>},
 * verified on {@code net.minecraft.server.v1_12_R1.World} — and keeping the nearest live,
 * non-spectating one by {@code getDistanceSq}. The mob's {@code EntitySenses} lists were
 * deliberately not used: which of the two list fields on {@code EntitySenses} is the populated
 * one cannot be established from the bytecode available here, and picking the wrong one would
 * silently make the thief flee blind. The player set is a plain verified public field and
 * cannot be wrong.
 *
 * <p>With no player in range the mob flees in a random horizontal direction instead, so a lone
 * thief in an empty arena still runs away from where it picked the item up.
 */
public class FleeGoal extends AlienGoal {

    /**
     * Ticks between two destination recalculations. One second: long enough that the path
     * survives, short enough that a player following the thief keeps steering it.
     */
    private static final int REPATH_INTERVAL_TICKS = 20;

    /**
     * Path speed multiplier handed to navigation. One is full movement speed, which already
     * includes the steal boost applied to the movement attribute.
     */
    private static final double PATH_SPEED = 1.0D;

    /**
     * Yaw and pitch deltas used when glancing back at the player mid-flight. Both are per-tick
     * degrees, so these are deliberately slow.
     */
    private static final float LOOK_DELTA = 15.0F;

    /**
     * Below this length the mob-to-player vector carries no usable direction, which happens when
     * they are standing inside each other.
     */
    private static final double MIN_DIRECTION_LENGTH = 1.0E-4D;

    private final EggThief thief;
    private final double fleeDistance;

    /**
     * Ticks left before the destination is recomputed.
     */
    private int ticksUntilRepath;

    /**
     * @param thief       the mob this goal drives
     * @param fleeDistance how far, in blocks, to try to get from a player in one leg
     */
    public FleeGoal(EggThief thief, double fleeDistance) {
        this.thief = thief;
        this.fleeDistance = fleeDistance;
        setMutexBits(1);
    }

    @Override
    public boolean shouldStart() {
        return this.thief != null
                && this.thief.isAlive()
                && this.thief.getState() == EggThief.State.FLEEING;
    }

    @Override
    public void startExecuting() {
        // Flee on the first tick the goal runs, rather than standing still for a second.
        this.ticksUntilRepath = 0;
    }

    @Override
    public void updateTask() {
        if (this.ticksUntilRepath > 0) {
            this.ticksUntilRepath--;
            return;
        }
        this.ticksUntilRepath = REPATH_INTERVAL_TICKS;
        navigateAway();
    }

    /**
     * Picks a point to run to and asks navigation to go there, glancing back at the player while
     * doing it.
     */
    private void navigateAway() {
        EntityHuman threat = nearestPlayer();
        if (threat == null) {
            fleeRandomly();
            return;
        }

        double dx = this.thief.getX() - threat.getX();
        double dz = this.thief.getZ() - threat.getZ();
        runAway(dx, dz);

        // Look back while running. ControllerLook.a(Entity, float, float) snapshots the target's
        // position and its two per-tick rotation deltas.
        this.thief.getControllerLook().a(threat, LOOK_DELTA, LOOK_DELTA);
    }

    /**
     * Runs in a random horizontal direction, for when no player is in range to be chased by.
     */
    private void fleeRandomly() {
        double angle = this.thief.random.nextDouble() * Math.PI * 2.0D;
        runAway(Math.cos(angle), Math.sin(angle));
    }

    /**
     * Walks {@link #fleeDistance} blocks along the normalised {@code (dx, dz)} direction.
     *
     * @param dx the x component of the direction to flee along
     * @param dz the z component of the direction to flee along
     */
    private void runAway(double dx, double dz) {
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < MIN_DIRECTION_LENGTH) {
            return;
        }

        this.thief.navigation.a(
                this.thief.getX() + dx / length * this.fleeDistance,
                this.thief.getY(),
                this.thief.getZ() + dz / length * this.fleeDistance,
                PATH_SPEED);
    }

    /**
     * @return the closest live, non-spectating player, or {@code null} when the server has none
     */
    private EntityHuman nearestPlayer() {
        EntityHuman nearest = null;
        double nearestDistanceSq = Double.MAX_VALUE;

        for (EntityHuman player : this.thief.world.players) {
            if (player == null || !player.isAlive() || player.isSpectator()) {
                continue;
            }

            double distanceSq = player.getDistanceSq(this.thief);
            if (distanceSq >= nearestDistanceSq) {
                continue;
            }
            nearest = player;
            nearestDistanceSq = distanceSq;
        }
        return nearest;
    }

}
