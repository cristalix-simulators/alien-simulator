package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.EntitySmallFireball;
import net.minecraft.server.v1_12_R1.World;

import java.util.logging.Level;

/**
 * Ranged attack of the alien ifrit: fires vanilla {@code EntitySmallFireball} projectiles.
 *
 * <p>Reusing an already registered NMS projectile is a hard requirement, not a preference — a
 * custom NMS entity class would be unknown to {@code CraftEntity.getEntity} and would make the
 * entity tracker throw {@code AssertionError("Unknown entity …")} every tick. This is the same
 * call sequence the vanilla blaze uses, so the fireballs are ordinary client-visible fireballs.
 *
 * <p>The ifrit refuses to fire inside {@link #MINIMUM_RANGE}: a fireball at arm's length is a
 * guaranteed self-inflicted hit, and the ifrit has no melee goal to fall back on.
 *
 * <p><b>The ifrit does not kite.</b> Nothing backs it away from a target that closes the distance:
 * {@code PathfinderGoalRandomStroll} picks a random nearby point, which is wandering, not
 * retreating, and no retreat goal exists because a genuine one would need a new goal class. The
 * only effect of the minimum range is therefore that the ifrit stops shooting and stands there
 * while the target comes to it; the approach goal from {@code HostileGoals} is the only thing that
 * moves the mob toward a target, and it moves toward it, never away.
 *
 * <p>There is no continuation check, so {@link #updateTask()} re-validates range and line of
 * sight before every shot: the target can break cover or walk out of range while the goal is
 * still running.
 *
 * <h2>Why the cooldown lives in the field</h2>
 * {@link AlienGoal} maps {@code a()} to {@link #shouldStart()}, and {@code PathfinderGoal.b()} —
 * the continuation check the goal selector runs on an already-running goal — delegates to
 * {@code a()} as well. So {@code shouldStart()} does double duty, the selector re-evaluates it
 * every tick, and a target that dips behind a single block for one tick resets the goal and starts
 * it again. Seeding the cooldown from {@code startExecuting()} would refill it from zero on every
 * one of those restarts, letting a strafing player hold the mob at zero shots per second
 * indefinitely. The countdown is therefore initialised at the field and never re-seeded.
 */
public class FireballGoal extends AlienGoal {

    /**
     * Maximum firing distance in blocks.
     */
    private static final double RANGE = 20.0D;

    /**
     * Below this distance, in blocks, the ifrit holds its fire and lets the target come to it.
     */
    private static final double MINIMUM_RANGE = 4.0D;

    /**
     * Ticks between two shots.
     */
    private static final int COOLDOWN_TICKS = 50;

    /**
     * Eye height of a standing mob, in blocks. There is no eye-position accessor on
     * {@code Entity} in this fork, so the eye is derived from the position.
     */
    private static final double EYE_HEIGHT = 1.62D;

    /**
     * Yaw and pitch rotation speed handed to the look controller, in degrees per tick.
     */
    private static final float TURN_SPEED = 30.0F;

    /**
     * Squared distance below which a direction vector is considered degenerate.
     */
    private static final double DEGENERATE = 1.0E-4D;

    private final AbstractEntity mob;

    /**
     * Ticks left before the next shot. Initialised here rather than in the inherited
     * {@code startExecuting()} — see the class Javadoc.
     */
    private int cooldownTicks = COOLDOWN_TICKS;

    /**
     * @param mob the ifrit this goal drives
     */
    public FireballGoal(AbstractEntity mob) {
        this.mob = mob;
        setMutexBits(FREE_MUTEX_BIT);
    }

    @Override
    public boolean shouldStart() {
        return getTargetInReach() != null;
    }

    @Override
    public void updateTask() {
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
        }
        if (this.cooldownTicks > 0) {
            return;
        }
        EntityLiving target = getTargetInReach();
        if (target == null) {
            return;
        }
        if (fire(target)) {
            this.cooldownTicks = COOLDOWN_TICKS;
        }
    }

    /**
     * @return the current target when it can be shot at right now, otherwise {@code null}
     */
    private EntityLiving getTargetInReach() {
        if (!this.mob.isAlive()) {
            return null;
        }
        EntityLiving target = this.mob.getGoalTarget();
        if (target == null || !target.isAlive()) {
            return null;
        }
        double distanceSquared = this.mob.getDistanceSq(target);
        if (distanceSquared > RANGE * RANGE || distanceSquared < MINIMUM_RANGE * MINIMUM_RANGE) {
            return null;
        }
        return this.mob.hasLineOfSight(target) ? target : null;
    }

    /**
     * Aims at the target and throws the fireball.
     *
     * @param target the already-validated living target
     * @return whether the world accepted the projectile
     */
    private boolean fire(EntityLiving target) {
        // Eye-to-eye vector. Both mobs and players are standing, so the shared EYE_HEIGHT
        // cancels out and the shot is level unless the target is on different ground.
        double dx = target.locX - this.mob.locX;
        double dy = target.locY + EYE_HEIGHT - (this.mob.locY + EYE_HEIGHT);
        double dz = target.locZ - this.mob.locZ;

        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length <= DEGENERATE) {
            // Mobs are coincident: there is no direction worth shooting in.
            return false;
        }
        dx /= length;
        dy /= length;
        dz /= length;

        // Purely cosmetic. The look controller turns gradually, so it never finishes the
        // rotation before the shot has left; the aim above is what actually lands the fireball.
        this.mob.lookController.a(target, TURN_SPEED, TURN_SPEED);

        World world = this.mob.world;
        // The constructor records the shooter and stores the direction via setDirection(..),
        // which is what drives the fireball's motion — no separate shoot call is needed.
        EntitySmallFireball fireball = new EntitySmallFireball(world, this.mob, dx, dy, dz);
        if (world.addEntity(fireball)) {
            return true;
        }

        // The chunk unloaded between the target check and here, or another plugin cancelled the
        // CreatureSpawnEvent. FINE rather than WARNING — equivalent to EventPriority.LOWEST, and
        // not more severe: a world whose spawn events are cancelled is a legitimate server setup,
        // not a fault in this goal, and this runs per mob per cooldown, so a louder level would
        // only spam the console. The message is built lazily so a disabled level costs nothing.
        world.getServer().getLogger().log(Level.FINE, () -> String.format(
                "Ifrit fireball rejected at %.1f/%.1f/%.1f, the shot is not counted against the cooldown.",
                fireball.locX, fireball.locY, fireball.locZ));
        return false;
    }

}
