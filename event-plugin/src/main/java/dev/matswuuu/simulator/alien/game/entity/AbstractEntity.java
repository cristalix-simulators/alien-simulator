package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.alien.game.entity.hook.AlienDamageListener;
import dev.matswuuu.simulator.alien.game.entity.hook.AlienDeathListener;
import dev.matswuuu.simulator.alien.game.entity.hook.StealableProvider;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import lombok.Getter;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityDamageSource;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.EntityZombie;
import net.minecraft.server.v1_12_R1.EnumMonsterType;
import net.minecraft.server.v1_12_R1.GenericAttributes;
import net.minecraft.server.v1_12_R1.IAttribute;
import net.minecraft.server.v1_12_R1.SoundEffect;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;

import java.util.logging.Level;

/**
 * Base class for every alien mob.
 *
 * <p>It extends {@link EntityZombie} rather than introducing a new NMS entity type, because
 * {@code CraftEntity.getEntity} dispatches on {@code instanceof} and the vanilla class-to-id
 * registry resolves an unregistered subclass to its parent's network id. Inventing a brand new
 * NMS entity class would make the entity tracker throw
 * {@code AssertionError("Unknown entity …")} every tick.
 *
 * <h2>Constructor ordering</h2>
 * Two virtual methods run <em>during</em> {@code super(world)}:
 * <ul>
 *     <li>{@code initAttributes()} — from the {@code EntityLiving} constructor</li>
 *     <li>{@code r()} (goal registration) — from the {@code EntityInsentient} constructor</li>
 * </ul>
 * Neither can read subclass state, so {@link #r()} installs nothing and the constructor body
 * performs the real wiring once {@code goalSelector} and {@code targetSelector} exist. Per-mob
 * tuning is applied afterwards via {@link #applyProfile(AlienMobProfile)}.
 *
 * <p>Subclasses must therefore create their goal objects inside {@link #setupGoals()} and not in
 * field initialisers: {@code setupGoals()} is invoked from the constructor body, which runs
 * before any subclass field initialiser.
 *
 * <p>Hitbox resizing is intentionally not supported — {@code EntityZombie.setSize(float, float)}
 * and {@code EntityZombie.a(float)} are both {@code final} in this fork.
 *
 * <p>Only the two hook setters below are exposed. There is deliberately no {@code setProfile}:
 * tuning is applied by {@link #applyProfile(AlienMobProfile)}, which also assigns the profile
 * field and applies the model and display name, and a plain field setter would silently produce a
 * mob with default attributes, no model and no name.
 */
@Getter
public abstract class AbstractEntity extends EntityZombie {

    private AlienMobProfile profile;
    private StealableProvider stealableProvider;
    private AlienDeathListener deathListener;
    private AlienDamageListener damageListener;

    public AbstractEntity(World world) {
        super(world);
        this.goalSelector.clear();
        this.targetSelector.clear();
        setupGoals();
    }

    /**
     * Installs this mob's goals and target goals. Called from the constructor body, after the
     * vanilla goal selectors exist — never from {@link #r()}, which runs before subclass state
     * is ready.
     */
    protected abstract void setupGoals();

    /**
     * Deliberately installs no goals.
     *
     * <p>{@code EntityInsentient}'s constructor calls this before any subclass field initialiser
     * runs, and the vanilla body would otherwise also install {@code EntityZombie}'s village and
     * iron-goal targeting via {@code do_()}. Goals are wired from the constructor body instead.
     */
    @Override
    public void r() {
        // Intentionally empty — see the class Javadoc on constructor ordering.
    }

    @Override
    public void initAttributes() {
        super.initAttributes();
        getAttributeMap().b(GenericAttributes.maxHealth).setValue(20.0D);
        getAttributeMap().b(GenericAttributes.MOVEMENT_SPEED).setValue(0.28D);
        getAttributeMap().b(GenericAttributes.FOLLOW_RANGE).setValue(32.0D);
        getAttributeMap().b(GenericAttributes.ATTACK_DAMAGE).setValue(3.0D);
    }

    @Override
    public void i() {
        super.i();
        tickAbilities();
    }

    /**
     * Per-tick ability state. Mobs with timers or placed blocks override this.
     */
    protected void tickAbilities() {
    }

    /**
     * Invoked before the mob is removed, so subclasses can resolve what they were carrying.
     */
    protected void onDeath(DamageSource source) {
    }

    /**
     * @param stealableProvider supplies what this mob carries, or {@code null} when it carries
     *                          nothing
     */
    public void setStealableProvider(StealableProvider stealableProvider) {
        this.stealableProvider = stealableProvider;
    }

    /**
     * @param deathListener notified when this mob dies, or {@code null} for no notification
     */
    public void setDeathListener(AlienDeathListener deathListener) {
        this.deathListener = deathListener;
    }

    /**
     * @param damageListener notified when this mob takes damage from a player, or {@code null} for
     *                       no notification
     */
    public void setDamageListener(AlienDamageListener damageListener) {
        this.damageListener = damageListener;
    }

    /**
     * Applies post-construction tuning: attributes, Bedrock model and display name.
     *
     * <p>This is the <em>only</em> supported way to apply tuning. It is not a plain field setter —
     * it also stores the profile and applies the model and display name, so no {@code setProfile}
     * exists.
     *
     * @param profile the tuning to apply, or {@code null} to leave the neutral defaults in place
     */
    public void applyProfile(AlienMobProfile profile) {
        if (profile == null) {
            return;
        }
        this.profile = profile;

        setAttributeValue(GenericAttributes.maxHealth, profile.getMaxHealth());
        setHealth((float) profile.getMaxHealth());
        setAttributeValue(GenericAttributes.ATTACK_DAMAGE, profile.getDamage());
        setAttributeValue(GenericAttributes.MOVEMENT_SPEED, profile.getMovementSpeed());
        setAttributeValue(GenericAttributes.FOLLOW_RANGE, profile.getFollowRange());
        setAttributeValue(GenericAttributes.KNOCKBACK_RESISTANCE, profile.getKnockbackResistance());

        if (profile.getDisplayName() != null) {
            this.setCustomName(profile.getDisplayName());
            this.setCustomNameVisible(true);
        }
        if (profile.getModelDisplay() != null) {
            // The NMS overload is selected explicitly: AbstractEntity is an NMS Entity, not a
            // Bukkit one, but the cast documents which of the two overloads is meant.
            ModelDisplayUtils.applyModel((Entity) this, profile.getModelDisplay());
        }
    }

    /**
     * Reports player-inflicted damage to the {@link AlienDamageListener}, then defers.
     *
     * <p>Safe to place here rather than in each mob: {@code MagmaBrute} overrides
     * {@code damageEntity} but delegates to {@code super}, so a single override on this base
     * covers every subclass regardless of how they filter their own damage.
     *
     * <p>The listener call is contained so that a throwing host cannot escape an exception out of
     * {@code damageEntity} and into vanilla's damage pipeline, and cannot discard the
     * {@code damaged} value this method returns. That is the whole benefit here, and it is weaker
     * than the one {@link #die(DamageSource)} gets, so read that comment for the contrast rather
     * than as a parallel: there the listener runs <em>before</em> {@code super.die(source)}, so a
     * throw really would abort the teardown. Here {@code super.damageEntity(source, amount)} has
     * already returned by the time the listener runs, so a throw could no longer prevent the hit
     * from landing — it would only skip {@code return damaged}.
     */
    @Override
    public boolean damageEntity(DamageSource source, float amount) {
        boolean damaged = super.damageEntity(source, amount);
        if (damaged && damageListener != null
                && source instanceof EntityDamageSource damage
                && damage.getEntity() instanceof EntityHuman attacker) {
            try {
                damageListener.onAlienDamaged(this, attacker);
            } catch (RuntimeException e) {
                this.world.getServer().getLogger()
                        .log(Level.SEVERE, "Alien damage listener threw for " + this, e);
            }
        }
        return damaged;
    }

    /**
     * @param attribute the attribute to read
     * @return the current value, or {@code 0.0} when the entity does not have that attribute
     *
     * <p>Public rather than protected because goals in a sibling package read it too:
     * {@code AlienTargetGoal} needs the mob's follow range to bound its nearest-player scan, and
     * the unguarded {@code getAttributeMap().a(attribute)} would NPE on a mob type that never
     * registers one.
     */
    public double getAttributeValue(IAttribute attribute) {
        var instance = getAttributeMap().a(attribute);
        return instance == null ? 0.0D : instance.getValue();
    }

    /**
     * @param attribute the attribute to write, creating it if the entity does not have it yet
     * @param value     the new value
     */
    protected void setAttributeValue(IAttribute attribute, double value) {
        getAttributeMap().b(attribute).setValue(value);
    }

    /**
     * @return this mob's current position as a Bukkit {@link Location}
     */
    protected Location getBukkitLocation() {
        return new Location(this.world.getWorld(), this.locX, this.locY, this.locZ);
    }

    @Override
    public void die(DamageSource source) {
        onDeath(source);

        if (deathListener != null && source instanceof EntityDamageSource damage
                && damage.getEntity() instanceof EntityHuman human) {
            try {
                deathListener.onAlienDeath(this, human);
            } catch (RuntimeException e) {
                // die() is reached from EntityLiving.damageEntity during the entity tick, and this
                // call runs before super.die(source). A throwing host would therefore abort the
                // method before the dead flag is ever set, so the mob is never removed and the
                // same throw repeats every tick — an undeletable mob plus continuous log spam.
                // Contain it here and let the teardown finish; the throw is always logged, never
                // swallowed silently. damageEntity() contains its listener too, but for a weaker
                // reason: it calls super first, so there a throw could only stop the exception
                // escaping and the returned value being lost, not the hit being applied.
                this.world.getServer().getLogger()
                        .log(Level.SEVERE, "Alien death listener threw for " + this, e);
            }
        }
        super.die(source);
    }

    @Override
    public void dropDeathLoot(boolean looted, int looting) {
        // No drops: aliens are arena content, not loot sources.
    }

    @Override
    public void dropEquipment(boolean looted, int looting) {
        // No equipment drops.
    }

    @Override
    public boolean isDropExperience() {
        return false;
    }

    @Override
    public EnumMonsterType getMonsterType() {
        return EnumMonsterType.UNDEFINED;
    }

    @Override
    public boolean isDrowning() {
        return false;
    }

    @Override
    public void convertToDrowned() {
        // Aliens do not turn into drowned.
    }

    /**
     * Daylight-burning gate. Returns {@code false} so aliens do not burn under a sky-lit sky.
     *
     * <p>Note: the design spec's {@code dr()} is <em>not</em> this method. Verified against
     * {@code diamondpaper-1.5.4.jar}, {@code dr()} simply returns the field {@code bB}, which is
     * only ever assigned by {@code p(boolean)} — the drowned-conversion flag whose setter also
     * toggles the break-door goal. The real daylight check lives in {@code n()}, which gates on
     * {@code World.D()} (daytime), {@code !isBaby()}, this method, {@code aw()} (light level) and
     * {@code World.h(BlockPosition)} (can see sky) before firing {@code EntityCombustEvent} and
     * calling {@code setOnFire(int)}. This method has exactly one call site, the one inside
     * {@code n()}, so returning {@code false} disables daylight burning without side effects.
     */
    @Override
    public boolean p() {
        return false;
    }

    @Override
    public SoundEffect F() {
        return null;
    }

    @Override
    public SoundEffect d(DamageSource source) {
        return null;
    }

    @Override
    public SoundEffect cf() {
        return null;
    }

    @Override
    public SoundEffect dm() {
        return null;
    }

}
