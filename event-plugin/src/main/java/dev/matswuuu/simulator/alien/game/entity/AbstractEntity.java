package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.alien.game.entity.hook.AlienDamageListener;
import dev.matswuuu.simulator.alien.game.entity.hook.AlienDeathListener;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.server.v1_12_R1.*;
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
    @Setter
    private AlienDeathListener deathListener = (_, _) -> {};
    @Setter
    private AlienDamageListener damageListener = (_, _) -> {};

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
            setCustomName(profile.getDisplayName());
            setCustomNameVisible(true);
        }
        if (profile.getModelDisplay() != null) {
            ModelDisplayUtils.applyModel(this, profile.getModelDisplay());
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
        if (damaged
                && source instanceof EntityDamageSource damage
                && damage.getEntity() instanceof EntityHuman attacker) {
            damageListener.onAlienDamaged(this, attacker);
        }
        return damaged;
    }

    public double getAttributeValue(IAttribute attribute) {
        var instance = getAttributeMap().a(attribute);
        return instance == null ? 0 : instance.getValue();
    }

    public void setAttributeValue(IAttribute attribute, double value) {
        AttributeMapBase attributes = getAttributeMap();
        var instance = attributes.a(attribute) == null ? attributes.b(attribute) : attributes.a(attribute);
        instance.setValue(value);
    }

    protected Location getLocation() {
        return new Location(this.world.getWorld(), this.locX, this.locY, this.locZ);
    }

    @Override
    public void die(DamageSource source) {
        onDeath(source);

        if (source instanceof EntityDamageSource damage
                && damage.getEntity() instanceof EntityHuman human) {
            deathListener.onAlienDeath(this, human);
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
