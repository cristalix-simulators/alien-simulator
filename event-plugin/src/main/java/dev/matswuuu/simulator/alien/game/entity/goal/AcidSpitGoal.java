package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.EntityPotion;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_12_R1.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.logging.Level;

/**
 * Ranged attack of the acid spitter: hurts the target and lobs a vanilla {@code EntityPotion}
 * carrying a splash potion of slowness at it.
 *
 * <p>Reusing {@code EntityPotion} is deliberate. A custom NMS projectile class would be unknown
 * to {@code CraftEntity.getEntity}, which throws
 * {@code AssertionError("Unknown entity …")} from the entity tracker every tick, so the
 * slowness comes from real vanilla behaviour instead. What the vanilla projectile cannot supply is
 * the damage: {@code EntityPotion.a(MovingObjectPosition, List<MobEffect>)} grows its bounding
 * box by {@code (4, 2, 4)}, collects the living entities inside it and applies {@code MobEffect}s
 * to them — its only {@code damageEntity} call is the one inside
 * {@code MobEffectList.applyInstantEffect}, which slowness never reaches because slowness is not
 * an instant effect. The damage is therefore dealt by this goal, not by the potion.
 *
 * <p>The aim is the unit vector from this mob's eye to the target's eye. Vanilla projectile
 * gravity bends the arc, so the shot does not travel perfectly flat, but the splash area is
 * grown by {@code (4, 2, 4)} blocks and that is enough to cover the residual drop over the
 * whole firing range.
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
public class AcidSpitGoal extends AlienGoal {

    /**
     * Maximum firing distance in blocks.
     */
    private static final double RANGE = 16.0D;

    /**
     * Ticks between two shots.
     */
    private static final int COOLDOWN_TICKS = 40;

    /**
     * Damage dealt by the shot, in half-hearts, applied to the target before the potion is thrown.
     *
     * <p>Deliberately not the mob's {@code GenericAttributes.ATTACK_DAMAGE}: that attribute tunes
     * the melee swing, which a ranged mob never performs, and the shot is the mob's only attack.
     * Four is a shade above the 3.0 melee default of {@code AbstractEntity} because the same shot
     * also carries the debuff. The source is a plain entity damage source, so the hit still goes
     * through normal armour absorption.
     */
    private static final float SHOT_DAMAGE = 4.0F;

    /**
     * Amplifier of the slowness effect carried by the potion, i.e. Slowness II.
     */
    private static final int SLOWNESS_AMPLIFIER = 1;

    /**
     * Duration of the slowness effect carried by the potion, in ticks.
     */
    private static final int SLOWNESS_DURATION_TICKS = 60;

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
     * Launch speed in blocks per tick; the vanilla thrown-potion speed.
     */
    private static final float SHOT_SPEED = 1.5F;

    /**
     * Random spread factor handed to {@code EntityProjectile.shoot(..)}.
     */
    private static final float SHOT_INACCURACY = 1.0F;

    /**
     * Squared distance below which a direction vector is considered degenerate.
     */
    private static final double DEGENERATE = 1.0E-4D;

    private final AbstractEntity mob;

    /**
     * Bukkit-side prototype of the slowness splash potion. Converted to an NMS item on every
     * shot, because a projectile is free to mutate the stack it was handed.
     */
    private final ItemStack slownessSplashPotion;

    /**
     * Ticks left before the next shot. Initialised here rather than in the inherited
     * {@code startExecuting()} — see the class Javadoc.
     */
    private int cooldownTicks = COOLDOWN_TICKS;

    /**
     * @param mob the spitter this goal drives
     */
    public AcidSpitGoal(AbstractEntity mob) {
        this.mob = mob;
        this.slownessSplashPotion = createSlownessSplashPotion();
        setMutexBits(FREE_MUTEX_BIT);
    }

    /**
     * Builds a single splash potion of slowness through the Bukkit item API, so the resulting NMS
     * stack is byte-for-byte what a player drinking and throwing it would produce.
     */
    private static ItemStack createSlownessSplashPotion() {
        ItemStack potion = new ItemStack(Material.SPLASH_POTION);
        PotionMeta meta = (PotionMeta) potion.getItemMeta();
        if (meta == null) {
            // Defensive: without metadata the stack is still a valid splash potion, it simply
            // carries no effect, so the shot degrades to a harmless vanilla splash.
            return potion;
        }
        // force=true, so this effect replaces anything inherited from the base potion.
        meta.addCustomEffect(new PotionEffect(PotionEffectType.SLOW,
                SLOWNESS_DURATION_TICKS, SLOWNESS_AMPLIFIER), true);
        // No setMainEffect(..): the deprecated call only reorders the custom effect list so the
        // client highlights one of several effects, and it returns false without touching
        // anything when the requested effect is already first. With a single custom effect it is
        // provably a no-op. The effect still reaches NMS because addCustomEffect(..) is what
        // writes the "CustomPotionEffects" NBT list, and PotionUtil.a(NBTTagCompound) — the method
        // EntityPotion.a(MovingObjectPosition) reads the splash effects with — appends that list
        // to the effects of the base PotionRegistry.
        potion.setItemMeta(meta);
        return potion;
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
        if (spit(target)) {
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
        if (this.mob.getDistanceSq(target) > RANGE * RANGE) {
            return null;
        }
        return this.mob.hasLineOfSight(target) ? target : null;
    }

    /**
     * Hurts the target, aims at it and throws the potion.
     *
     * <p>The damage is applied on every shot the mob manages to aim, not only on a confirmed hit.
     * A hit cannot be confirmed at the moment the shot is taken: the potion is lobbed with vanilla
     * inaccuracy and gravity, and {@code EntityPotion} reports nothing back to the shooter when it
     * lands. Gating the damage on the same range and line-of-sight check the shot already uses is
     * what stops the mob being a harmless debuffer — a target that breaks cover is never hurt, and
     * one that stays visible and in range is, whether or not the splash lands. The slowness stays
     * the reward for eating the shot.
     *
     * @param target the already-validated living target
     * @return whether the world accepted the projectile
     */
    private boolean spit(EntityLiving target) {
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

        // DamageSource.mobAttack(..) delegates to new EntityDamageSource("mob", this.mob), and
        // EntityDamageSource.getEntity() then returns the mob, so a shot that finishes a player is
        // credited to the mob. It is a plain entity source — DamageSource.ignoresArmor() is false
        // and the constructor adds the usual 0.1 exhaustion — so armour and invulnerability
        // frames behave as they do for any mob hit.
        target.damageEntity(DamageSource.mobAttack(this.mob), SHOT_DAMAGE);

        // Purely cosmetic. The look controller turns gradually, so it never finishes the
        // rotation before the shot has left; the aim above is what actually lands the potion.
        this.mob.lookController.a(target, TURN_SPEED, TURN_SPEED);

        World world = this.mob.world;
        // The (World, EntityLiving, ItemStack) constructor records the shooter, stores the item
        // and spawns the potion at the shooter's eye, but leaves its motion at zero — that is
        // what shoot(..) supplies.
        EntityPotion potion = new EntityPotion(world, this.mob,
                CraftItemStack.asNMSCopy(this.slownessSplashPotion));
        potion.shoot(dx, dy, dz, SHOT_SPEED, SHOT_INACCURACY);
        if (world.addEntity(potion)) {
            return true;
        }

        // The chunk unloaded between the target check and here, or another plugin cancelled the
        // CreatureSpawnEvent. FINE rather than WARNING — equivalent to EventPriority.LOWEST, and
        // not more severe: a world whose spawn events are cancelled is a legitimate server setup,
        // not a fault in this goal, and this runs per mob per cooldown, so a louder level would
        // only spam the console. The message is built lazily so a disabled level costs nothing.
        world.getServer().getLogger().log(Level.FINE, () -> String.format(
                "Acid spit projectile rejected at %.1f/%.1f/%.1f, the shot is not counted against the cooldown.",
                potion.locX, potion.locY, potion.locZ));
        return false;
    }

}
