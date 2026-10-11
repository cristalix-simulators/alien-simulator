package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import dev.matswuuu.simulator.alien.game.entity.goal.MagmaBruteFireGoal;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.World;

/**
 * Melee alien that scorches the ground where it fights.
 *
 * <p>Fire is not a projectile and not a new entity: the brute simply writes real fire blocks, so
 * the effect is fully client-visible and needs no custom renderer. The bookkeeping lives in
 * {@link MagmaBruteFireGoal}, which is both driven as a goal and ticked directly by
 * {@link #tickAbilities()}.
 *
 * <h2>Constructor ordering</h2>
 * {@link #setupGoals()} runs from the {@link AbstractEntity} constructor body, which is before any
 * {@code MagmaBrute} field initialiser. The fire goal is therefore created inside
 * {@code setupGoals()} and held in a plain non-final field rather than being built inline. The
 * constructor only returns once that has happened, so {@code fireGoal} is always set for every
 * mob that exists — nothing downstream ever has to cope with it being absent.
 */
public class MagmaBrute extends AbstractEntity {

    /**
     * Horizontal radius, in blocks, of the burning ground laid around a victim.
     */
    private static final int FIRE_RADIUS = 3;

    /**
     * How long each planted fire block survives before it is cleared, in ticks.
     */
    private static final int FIRE_DURATION_TICKS = 200;

    /**
     * Goal priority of the fire goal. It sits between melee (2) and wandering (7) so it yields to
     * the attack but not to idle behaviour.
     */
    private static final int FIRE_GOAL_PRIORITY = 3;

    /**
     * Not {@code final} and not initialised inline: {@link #setupGoals()} assigns it, and that
     * happens before field initialisers would run. See the class Javadoc.
     */
    private MagmaBruteFireGoal fireGoal;

    public MagmaBrute(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.install(this);
        this.fireGoal = new MagmaBruteFireGoal(this, FIRE_RADIUS, FIRE_DURATION_TICKS);
        this.goalSelector.a(FIRE_GOAL_PRIORITY, this.fireGoal);
    }

    /**
     * Fixed tuning constant, available as soon as the mob is constructed.
     *
     * @return the horizontal radius, in blocks, of the burning ground this mob lays
     */
    public int getFireRadius() {
        return FIRE_RADIUS;
    }

    /**
     * Fixed tuning constant, available as soon as the mob is constructed.
     *
     * @return how long, in ticks, each fire block this mob plants survives
     */
    public int getFireDurationTicks() {
        return FIRE_DURATION_TICKS;
    }

    /**
     * Vanilla melee entry point. On a landed hit the victim is left standing in fire.
     *
     * @param target the entity being attacked
     * @return whether the hit landed
     */
    @Override
    public boolean B(Entity target) {
        boolean hit = super.B(target);
        if (hit && this.fireGoal != null) {
            this.fireGoal.ignite(target.locX, target.locY, target.locZ);
        }
        return hit;
    }

    /**
     * Clears fire whose lifetime has run out. Driven from here rather than from the goal, so it
     * keeps running while the goal is not the active task.
     */
    @Override
    protected void tickAbilities() {
        if (this.fireGoal != null) {
            this.fireGoal.expireFire();
        }
    }

    /**
     * Rejects fire and lava damage, making this mob fire-immune.
     *
     * <p>Scorching the ground is the brute's own attack, and the disc it writes is
     * {@code FIRE_RADIUS} blocks wide around a victim that the brute is itself standing in — at
     * melee range the brute is inside its own fire and walks into it. Excluding the brute's own
     * column from the disc would only patch that one self-inflicted case; rejecting the damage
     * instead also covers {@code EntityZombie.B(Entity)}, which propagates fire to its victim
     * through {@code EntityCombustByEntityEvent}, and any unrelated fire or lava in the arena.
     *
     * <p>Note this also stops {@code EntityLiving} from running its fire-damage bookkeeping for
     * these sources — that is the intended trade, since a fire-immune mob should not be on fire at
     * all. Signatures verified against {@code diamondpaper-1.5.4.jar}: the override point is
     * {@code public boolean damageEntity(DamageSource, float)}, declared on {@code Entity} and
     * overridden (non-final) by {@code EntityZombie} and {@code EntityLiving}.
     *
     * @param source the damage source
     * @param amount the damage amount
     * @return whether the mob actually took damage
     */
    @Override
    public boolean damageEntity(DamageSource source, float amount) {
        if (source == DamageSource.FIRE || source == DamageSource.LAVA) {
            return false;
        }
        return super.damageEntity(source, amount);
    }

}
