# Custom NMS Mob System — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a reusable NMS-based custom mob system to `event-plugin` with five ability-bearing alien mobs.

**Architecture:** `AbstractEntity extends EntityZombie` (obfuscated NMS `v1_12_R1`). All five mobs subclass it. Abilities that navigate or target are `PathfinderGoal`s; pure state is driven from `i()`. Tuning is applied post-construction because two virtual methods run during `super(world)`. Host events supply stealable lookup and death notification through small interfaces.

**Tech Stack:** Java 25, Gradle, DiamondPaper 1.5.4 (Minecraft 1.12.2, obfuscated NMS `net.minecraft.server.v1_12_R1`), Lombok, Bukkit API `ru.cristalix.core:bukkit-api:1.17.0`.

**Spec:** `docs/superpowers/specs/2026-09-29-custom-nms-mobs-design.md` — read it before implementing. It contains the verified NMS signature reference at the bottom. **Do not guess NMS signatures; use that section.**

## Global Constraints

- Module is `event-plugin`. Package root is `dev.matswuuu.simulator.alien.game.entity`.
- **All NMS classes are in `net.minecraft.server.v1_12_R1` — including `PathfinderGoal`, `PathfinderGoalSelector` and `NavigationAbstract`. There is no `.pathfinder` subpackage.**
- NMS methods have obfuscated names. Where a Paper-fork *named* alias exists, prefer it (`die(DamageSource)`, `isDrowning()`, `convertToDrowned()`, `getMonsterType()`, `dropDeathLoot(boolean,int)`, `dropEquipment(boolean,int)`, `isDropExperience()`).
- **Never create a new NMS entity class that does not subclass an existing registered NMS entity.** `CraftCustomEntity` does not exist on this server; an unknown class makes `CraftEntity.getEntity` throw `AssertionError` from the entity tracker every tick.
- **Never register a new `EntityTypes` id.** The client has no renderer for an unknown id and the mob would be invisible.
- All five mobs extend `AbstractEntity`. Do not add a second NMS base class.
- Do **not** implement spawning, arena wiring, or config suppliers.
- Do **not** modify `event-mod`, or anything in `plugin/`, `commons/`, `mod/`, `event-commons/`.
- Do **not** modify the existing `game.entity.EntityService` or `game.entity.config.*`.
- All code, comments and Javadoc in English.
- Use Lombok (`@Getter`, `@Builder`, `@Data`) consistent with the existing codebase.
- Empty catch blocks and `System.out` are not acceptable; log through the plugin logger if logging is needed.

## Verification Command

There is **no test infrastructure in this repository** — no test dependencies, and all `src/test/java` directories are empty. NMS mobs additionally cannot be unit-tested without a live Minecraft server. Therefore the only automated gate is compilation:

```sh
./gradlew :event-plugin:compileJava
```

Run this after every task. It must exit 0. Runtime behaviour is verified manually via the checklist in Task 6.

---

## File Structure

**Created — foundation**

| File | Responsibility |
|---|---|
| `game/entity/AlienGoal.java` | Readable base over obfuscated `PathfinderGoal` |
| `game/entity/AlienMobProfile.java` | Tuning data applied after construction |
| `game/entity/hook/Stealable.java` | Location plus an opaque host handle |
| `game/entity/hook/StealableProvider.java` | Host-supplied stealable lookup and outcomes |
| `game/entity/hook/AlienDeathListener.java` | Host-supplied death notification |

**Created — base**

| File | Responsibility |
|---|---|
| `game/entity/AbstractEntity.java` | NMS base class; quirk suppression, death handling, per-tick hook |

**Created — mobs and their goals**

| File | Responsibility |
|---|---|
| `game/entity/mobs/MagmaBrute.java` | Melee that leaves burning ground |
| `game/entity/mobs/AlienBruiser.java` | Melee with golem knockback + exhaustion |
| `game/entity/mobs/AcidSpitter.java` | Ranged potion: damage + slowness |
| `game/entity/mobs/AlienIfrit.java` | Ranged fireballs |
| `game/entity/mobs/EggThief.java` | Steal → flee → countdown |
| `game/entity/goal/HostileGoals.java` | Shared vanilla goal set for hostile mobs |
| `game/entity/goal/MagmaBruteFireGoal.java` | Places and expires fire blocks |
| `game/entity/goal/AcidSpitGoal.java` | Fires slowness potions at range |
| `game/entity/goal/FireballGoal.java` | Fires small fireballs at range |
| `game/entity/goal/EggTheftGoal.java` | Locates and steals a stealable |
| `game/entity/goal/FleeGoal.java` | Navigates away from the nearest player |

---

### Task 1: Foundation types

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AlienGoal.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AlienMobProfile.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/hook/Stealable.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/hook/StealableProvider.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/hook/AlienDeathListener.java`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `AlienGoal extends PathfinderGoal` — abstract `boolean shouldStart()`; overrides `a()`.
  - `AlienMobProfile` — mutable tuning object, Lombok `@Data @Builder`, with a `defaults()` static factory.
  - `Stealable` — record-like value: `Location getLocation()`, `Object getHandle()`.
  - `StealableProvider` — `Optional<Stealable> findStealable(AbstractEntity thief, double radius)`, `void onStolen(Stealable)`, `void onDropped(Stealable, Location)`, `void onExpired(Stealable)`.
  - `AlienDeathListener` — `void onAlienDeath(AbstractEntity alien, net.minecraft.server.v1_12_R1.EntityHuman killer)`.

- [ ] **Step 1: Create `AlienGoal`**

`PathfinderGoal` has exactly one abstract method, `a()`, and the goal selector calls it
directly — so `a()` must be implemented, while `startExecuting()` / `updateTask()` /
`onTaskReset()` are already named and can simply be overridden.

```java
package dev.matswuuu.simulator.alien.game.entity;

import net.minecraft.server.v1_12_R1.PathfinderGoal;

/**
 * Readable base over the obfuscated 1.12.2 goal API.
 *
 * <p>{@link PathfinderGoal#a()} is the only abstract method and is the one the vanilla goal
 * selector invokes directly, so it cannot be left to the named {@code shouldExecute()} alias.
 */
public abstract class AlienGoal extends PathfinderGoal {

    @Override
    public boolean a() {
        return shouldStart();
    }

    /**
     * @return whether this goal should start running
     */
    public abstract boolean shouldStart();

}
```

- [ ] **Step 2: Create `AlienMobProfile`**

Tuning applied after construction. Defaults must be sane for a hostile mob. Use Lombok
`@Data` and `@Builder`, and note the field is named `movementSpeed` and is the **final**
speed value (not a multiplier) so callers do not have to know the base.

```java
package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AlienMobProfile {

    private String displayName;
    private EntityModelDisplay modelDisplay;
    private double maxHealth;
    private double damage;
    private double movementSpeed;
    private double followRange;
    private double knockbackResistance;

    public static AlienMobProfile defaults() {
        return AlienMobProfile.builder()
                .maxHealth(20.0)
                .damage(3.0)
                .movementSpeed(0.28)
                .followRange(32.0)
                .knockbackResistance(0.0)
                .build();
    }

}
```

- [ ] **Step 3: Create `Stealable`**

```java
package dev.matswuuu.simulator.alien.game.entity.hook;

import lombok.Data;
import org.bukkit.Location;

/**
 * A thing an {@code EggThief} can carry off. The library never inspects {@link #getHandle()};
 * the hosting event owns whatever was actually stolen and decides what dropping it means.
 */
@Data
public class Stealable {

    private final Location location;
    private final Object handle;

}
```

- [ ] **Step 4: Create `StealableProvider`**

Referencing `AbstractEntity` from `hook` is fine — it is in the parent package.

```java
package dev.matswuuu.simulator.alien.game.entity.hook;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import org.bukkit.Location;

import java.util.Optional;

/**
 * Supplied by the hosting event so that {@code EggThief} can steal from it.
 *
 * <p>An event with nothing to steal simply does not register an implementation; the thief
 * then idles rather than misbehaving.
 */
public interface StealableProvider {

    /**
     * @param thief the mob looking for something to steal
     * @param radius search radius in blocks
     * @return the nearest available stealable, or empty if there is none
     */
    Optional<Stealable> findStealable(AbstractEntity thief, double radius);

    /**
     * Called once the thief has reached the stealable and taken it.
     */
    void onStolen(Stealable stealable);

    /**
     * Called when the thief dies while carrying, at the location it died.
     */
    void onDropped(Stealable stealable, Location location);

    /**
     * Called when the carry countdown expires.
     */
    void onExpired(Stealable stealable);

}
```

- [ ] **Step 5: Create `AlienDeathListener`**

```java
package dev.matswuuu.simulator.alien.game.entity.hook;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityHuman;

/**
 * Notified when an alien mob dies, so the hosting event can credit the killer.
 */
public interface AlienDeathListener {

    void onAlienDeath(AbstractEntity alien, EntityHuman killer);

}
```

- [ ] **Step 6: Compile**

Run: `./gradlew :event-plugin:compileJava`
Expected: FAIL — `AbstractEntity` does not exist yet, referenced by `StealableProvider` and
`AlienDeathListener`. This is expected at this point in the plan; it must compile after Task 2.

---

### Task 2: `AbstractEntity`

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AbstractEntity.java`

**Interfaces:**
- Consumes: `AlienMobProfile` (Task 1), `AlienDeathListener` (Task 1).
- Produces:
  - `public abstract class AbstractEntity extends EntityZombie`
  - `public AbstractEntity(World world)`
  - `protected abstract void setupGoals()`
  - `public void applyProfile(AlienMobProfile profile)`
  - `public void setStealableProvider(StealableProvider provider)`
  - `public StealableProvider getStealableProvider()`
  - `public void setDeathListener(AlienDeathListener listener)`
  - `public AlienDeathListener getDeathListener()`
  - `protected void tickAbilities()` — overridable per-tick hook, default no-op
  - `protected void onDeath(DamageSource source)` — overridable death hook, default no-op
  - `protected double getAttributeValue(IAttribute attribute)` — reads a base attribute safely
  - `protected void setAttributeValue(IAttribute attribute, double value)`

**Critical implementation notes — read before coding:**

`initAttributes()` is invoked from `EntityLiving`'s constructor and `r()` (goal registration)
from `EntityInsentient`'s constructor, both *during* `super(world)`. So:
- `r()` must install **no** goals. The constructor body does the real wiring, because at that
  point `goalSelector` and `targetSelector` have been created.
- `initAttributes()` may only set neutral constants.
- Per-mob tuning goes through `applyProfile`, which is called after construction.

`EntityZombie.setSize(float, float)` and `a(float)` are both `final`, so hitbox resizing is out
of scope. Do not attempt it.

`Entity.f(double, double, double)` is the vanilla knockback method under a renamed signature in
this Paper fork.

- [ ] **Step 1: Create the class skeleton with lifecycle wiring**

```java
package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.alien.game.entity.hook.AlienDeathListener;
import dev.matswuuu.simulator.alien.game.entity.hook.StealableProvider;
import dev.matswuuu.simulator.alien.game.entity.hook.Stealable;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityZombie;
import net.minecraft.server.v1_12_R1.GenericAttributes;
import net.minecraft.server.v1_12_R1.IAttribute;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;

@Getter
@Setter
public abstract class AbstractEntity extends EntityZombie {

    private AlienMobProfile profile;
    private StealableProvider stealableProvider;
    private AlienDeathListener deathListener;

    public AbstractEntity(World world) {
        super(world);
        this.goalSelector.clear();
        this.targetSelector.clear();
        setupGoals();
    }

    /**
     * Installs this mob's goals. Called from the constructor body, after the vanilla goal
     * selectors exist — never from {@link #r()}, which runs before subclass state is ready.
     */
    protected abstract void setupGoals();

    @Override
    public void r() {
        // Intentionally empty. EntityInsentient's constructor invokes r() before any subclass
        // field initialiser runs, so goals are wired from the constructor body instead.
    }

    @Override
    public void initAttributes() {
        super.initAttributes();
        getAttributeMap().b(GenericAttributes.maxHealth).setValue(20.0);
        getAttributeMap().b(GenericAttributes.MOVEMENT_SPEED).setValue(0.28);
        getAttributeMap().b(GenericAttributes.FOLLOW_RANGE).setValue(32.0);
        getAttributeMap().b(GenericAttributes.ATTACK_DAMAGE).setValue(3.0);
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
     * Applies post-construction tuning. Attributes, Bedrock model and display name.
     */
    public void applyProfile(AlienMobProfile profile) {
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
            ModelDisplayUtils.applyModel((Entity) this, profile.getModelDisplay());
        }
    }

    protected double getAttributeValue(IAttribute attribute) {
        var instance = getAttributeMap().a(attribute);
        return instance == null ? 0.0 : instance.getValue();
    }

    protected void setAttributeValue(IAttribute attribute, double value) {
        getAttributeMap().b(attribute).setValue(value);
    }

    protected Location getBukkitLocation() {
        return new Location(this.world.getWorld(), this.locX, this.locY, this.locZ);
    }
```

Note `AttributeMapBase` has both `a(IAttribute)` and `b(IAttribute)`; `b` is the
create-if-absent path used by `EntityInsentient.initAttributes()`. Use `b` for writes and `a`
for reads.

- [ ] **Step 2: Add the death handling**

Append these overrides. Silent despawn, no drops, no XP, and notify the host.

```java
    @Override
    public void die(DamageSource source) {
        onDeath(source);

        Entity attacker = source instanceof net.minecraft.server.v1_12_R1.EntityDamageSource damage
                ? damage.getEntity()
                : null;
        if (deathListener != null && attacker instanceof net.minecraft.server.v1_12_R1.EntityHuman human) {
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
    public net.minecraft.server.v1_12_R1.EnumMonsterType getMonsterType() {
        return net.minecraft.server.v1_12_R1.EnumMonsterType.UNDEFINED;
    }
```

- [ ] **Step 3: Add vanilla zombie quirk suppression**

Append these overrides, then close the class with the final `}`.

`dr()` is the daylight-burning predicate. **Verify it** by running
`javap -classpath <diamondpaper jar> -p -c net.minecraft.server.v1_12_R1.EntityZombie` and
confirming the body returns whether the zombie is exposed to sky light. If it is not the
daylight check, find the method that is and override that instead, adding a comment saying
which method it is.

```java
    @Override
    public boolean isDrowning() {
        return false;
    }

    @Override
    public void convertToDrowned() {
        // Aliens do not turn into drowned.
    }

    @Override
    public boolean dr() {
        // Aliens do not burn in daylight.
        return false;
    }

    @Override
    public net.minecraft.server.v1_12_R1.SoundEffect F() {
        return null;
    }

    @Override
    public net.minecraft.server.v1_12_R1.SoundEffect d(DamageSource source) {
        return null;
    }

    @Override
    public net.minecraft.server.v1_12_R1.SoundEffect cf() {
        return null;
    }

    @Override
    public net.minecraft.server.v1_12_R1.SoundEffect dm() {
        return null;
    }
```

- [ ] **Step 4: Compile**

Run: `./gradlew :event-plugin:compileJava`
Expected: PASS. If it fails on an NMS signature, check it against the verified reference at the
bottom of the spec — do not guess a substitute.

- [ ] **Step 5: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add NMS mob foundation and AbstractEntity base"
```

---

### Task 3: Shared hostile goal set

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/HostileGoals.java`

**Interfaces:**
- Consumes: `AbstractEntity` (Task 2), `AlienGoal` (Task 1).
- Produces: `public static void install(AbstractEntity mob)` and
  `public static void installRanged(AbstractEntity mob, double preferredDistance)`.

All mobs are hostile to players. This centralises the vanilla goal wiring so the five mobs do
not each hand-assemble it.

Priorities follow `EntityZombie.r()`: float, attack, wander, look, and the target selector.

- [ ] **Step 1: Create `HostileGoals`**

```java
package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityCreature;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.PathfinderGoalFloat;
import net.minecraft.server.v1_12_R1.PathfinderGoalHurtByTarget;
import net.minecraft.server.v1_12_R1.PathfinderGoalLookAtPlayer;
import net.minecraft.server.v1_12_R1.PathfinderGoalMeleeAttack;
import net.minecraft.server.v1_12_R1.PathfinderGoalNearestAttackableTarget;
import net.minecraft.server.v1_12_R1.PathfinderGoalRandomLookaround;
import net.minecraft.server.v1_12_R1.PathfinderGoalRandomStroll;

/**
 * The vanilla goal set shared by every hostile alien.
 */
public final class HostileGoals {

    private HostileGoals() {
    }

    /**
     * Installs melee-capable hostile goals.
     */
    public static void install(AbstractEntity mob) {
        mob.goalSelector.a(0, new PathfinderGoalFloat(mob));
        mob.goalSelector.a(2, new PathfinderGoalMeleeAttack((EntityCreature) mob, 1.0D, true));
        mob.goalSelector.a(7, new PathfinderGoalRandomStroll((EntityCreature) mob, 1.0D));
        mob.goalSelector.a(8, new PathfinderGoalLookAtPlayer(mob, EntityHuman.class, 8.0F));
        mob.goalSelector.a(8, new PathfinderGoalRandomLookaround(mob));

        mob.targetSelector.a(1, new PathfinderGoalHurtByTarget((EntityCreature) mob, true));
        mob.targetSelector.a(2, new PathfinderGoalNearestAttackableTarget<>(
                (EntityCreature) mob, EntityHuman.class, true));
    }

    /**
     * Installs hostile goals without melee; for mobs that attack at range.
     */
    public static void installRanged(AbstractEntity mob, double preferredDistance) {
        mob.goalSelector.a(0, new PathfinderGoalFloat(mob));
        mob.goalSelector.a(7, new PathfinderGoalRandomStroll((EntityCreature) mob, 1.0D));
        mob.goalSelector.a(8, new PathfinderGoalLookAtPlayer(mob, EntityHuman.class, 8.0F));
        mob.goalSelector.a(8, new PathfinderGoalRandomLookaround(mob));

        mob.targetSelector.a(1, new PathfinderGoalHurtByTarget((EntityCreature) mob, true));
        mob.targetSelector.a(2, new PathfinderGoalNearestAttackableTarget<>(
                (EntityCreature) mob, EntityHuman.class, true));
    }
}
```

If `installRanged`'s `preferredDistance` parameter ends up unused, remove it rather than
keeping a dead parameter.

- [ ] **Step 2: Compile**

Run: `./gradlew :event-plugin:compileJava`
Expected: PASS. If the casts to `EntityCreature` fail, `AbstractEntity` extends `EntityZombie`
which extends `EntityMonster` extends `EntityCreature`, so the cast is redundant — remove the
casts rather than adding a cast to a different type.

- [ ] **Step 3: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/HostileGoals.java
git commit -m "feat(event-plugin): add shared hostile goal set for alien mobs"
```

---

### Task 4: Melee mobs — `MagmaBrute` and `AlienBruiser`

These two share the same shape: extend `AbstractEntity`, install `HostileGoals.install(this)`,
and override `B(Entity)`.

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/MagmaBrute.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/MagmaBruteFireGoal.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/AlienBruiser.java`

**Interfaces:**
- Consumes: `AbstractEntity`, `AlienGoal`, `HostileGoals` (Tasks 2, 1, 3).
- Produces:
  - `MagmaBrute extends AbstractEntity` — `public MagmaBrute(World world)`
  - `AlienBruiser extends AbstractEntity` — `public AlienBruiser(World world)`
  - `MagmaBruteFireGoal extends AlienGoal` — `MagmaBruteFireGoal(MagmaBrute brute, int radius, int durationTicks)`

**Behaviour spec — `MagmaBrute`:**
- `B(Entity target)`: call `super.B(target)`, then plant fire.
- Fire is placed on ground-level blocks within `radius` of the target's position, only on
  blocks that are currently passable air, so it never replaces solid terrain.
- Each planted block is stored as a long block key with an expiry tick, in a
  `Map<Long, Integer>`.
- `tickAbilities()` decrements and removes expired entries, setting those blocks back to
  `Material.AIR` — but only if the block is still `Material.FIRE`, so a player's action in the
  meantime is not undone.
- Expose `getFireRadius()` and `getFireDurationTicks()` with sensible constants (radius 3,
  duration 200 ticks).

**Behaviour spec — `AlienBruiser`:**
- `B(Entity target)`: `super.B(target)`, then knockback, then exhaustion.
- Knockback: normalise the vector away from the bruiser to the target and apply via
  `target.f(dx * KNOCKBACK_STRENGTH, 0.35D, dz * KNOCKBACK_STRENGTH)`. Guard the degenerate
  case where the two are coincident (distance squared below 1.0E-4) by using a zero vector.
- Exhaustion: only when the target is an `EntityHuman`, add `0.1F` (the sprinting cost) to
  `((EntityHuman) target).foodData.exhaustionLevel`.
- Constants: `KNOCKBACK_STRENGTH = 1.0D`.

- [ ] **Step 1: Create `MagmaBruteFireGoal`**

This goal owns the fire bookkeeping. It starts on every tick once the brute has a target and
places fire when a cooldown elapses, so fire is laid down repeatedly while the brute fights,
not only on the first hit.

```java
package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AlienGoal;
import dev.matswuuu.simulator.alien.game.entity.mobs.MagmaBrute;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.EnumBlockProperty;
import net.minecraft.server.v1_12_R1.IBlockData;
import net.minecraft.server.v1_12_R1.Material;
import org.bukkit.Material as BukkitMaterial;
```

Do **not** use the above import aliasing — Java has no import aliasing. Use fully qualified
`org.bukkit.Material` where it collides with the NMS `Material`, and say so in a comment.

Implement instead:

- Fields: the `MagmaBrute`, the fire radius, the fire duration in ticks, a
  `Map<Long, Integer> placedFire` of block key to expiry tick, a cooldown counter.
- `shouldStart()`: return `true` when the brute is alive and has a target.
- `updateTask()`: on cooldown expiry, walk the block positions around the target within the
  radius, place fire on passable air at ground level only, record each with
  `getTicksLived() + duration`, and reset the cooldown.
- Expose `expireFire()` which the mob calls from `tickAbilities()`: for each entry whose
  expiry has passed, if the block is still fire, set it to air, then remove the entry.
- Use `IBlockData fire = Blocks.FIRE.defaultBlockData(EnumBlockProperty.AGE, 0)` and
  `world.setTypeAndData(position, fire, 3)` rather than the Bukkit API, to keep the mob
  self-contained in NMS. Confirm the exact `setTypeAndData` signature on `World` with
  `javap` before use.

- [ ] **Step 2: Create `MagmaBrute`**

```java
package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import dev.matswuuu.simulator.alien.game.entity.goal.MagmaBruteFireGoal;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.World;

public class MagmaBrute extends AbstractEntity {

    private static final int FIRE_RADIUS = 3;
    private static final int FIRE_DURATION_TICKS = 200;

    private final MagmaBruteFireGoal fireGoal = new MagmaBruteFireGoal(this, FIRE_RADIUS, FIRE_DURATION_TICKS);

    public MagmaBrute(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.install(this);
        this.goalSelector.a(3, this.fireGoal);
    }

    @Override
    public boolean B(Entity target) {
        boolean hit = super.B(target);
        if (hit) {
            this.fireGoal.ignite(target.locX, target.locY, target.locZ);
        }
        return hit;
    }

    @Override
    protected void tickAbilities() {
        this.fireGoal.expireFire();
    }

}
```

Note: the field initialiser for `fireGoal` runs after `super(world)`, which is why the
constructor body cannot install it. Because `setupGoals()` is itself called from the
constructor body, it runs *before* the field initialiser, so `fireGoal` would be null there.

**This is a real ordering bug.** Fix it by creating the goal inside `setupGoals()` and storing
it in a non-final field that is null-checked in `B(Entity)` and `tickAbilities()`. Rewrite
`MagmaBrute` accordingly and carry the same pattern into every other mob: **never initialise a
goal in a field initialiser, because `setupGoals()` runs first.**

- [ ] **Step 3: Create `AlienBruiser`**

`AlienBruiser` has no goal field, so it is straightforward.

```java
package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.World;

public class AlienBruiser extends AbstractEntity {

    private static final double KNOCKBACK_STRENGTH = 1.0D;
    private static final float EXHAUSTION_PER_HIT = 0.1F;

    public AlienBruiser(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.install(this);
    }

    @Override
    public boolean B(Entity target) {
        boolean hit = super.B(target);
        if (!hit) {
            return false;
        }

        knockback(target);

        if (target instanceof EntityHuman human) {
            human.foodData.exhaustionLevel += EXHAUSTION_PER_HIT;
        }
        return true;
    }

    private void knockback(Entity target) {
        double dx = target.locX - this.locX;
        double dz = target.locZ - this.locZ;
        double length = Math.sqrt(dx * dx + dz * dz);

        if (length < 1.0E-4D) {
            dx = 0.0D;
            dz = 0.0D;
        } else {
            dx /= length;
            dz /= length;
        }

        // Entity.f(double, double, double) is the vanilla knockback method, renamed in this fork.
        target.f(dx * KNOCKBACK_STRENGTH, 0.35D, dz * KNOCKBACK_STRENGTH);
    }

}
```

- [ ] **Step 4: Compile**

Run: `./gradlew :event-plugin:compileJava`
Expected: PASS.

- [ ] **Step 5: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add magma brute and alien bruiser mobs"
```

---

### Task 5: Ranged mobs — `AcidSpitter` and `AlienIfrit`

Both are the same shape: extend `AbstractEntity`, install `HostileGoals.installRanged(this, …)`,
and add a firing goal.

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/AcidSpitGoal.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/AcidSpitter.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/FireballGoal.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/AlienIfrit.java`

**Interfaces:**
- Consumes: `AbstractEntity`, `AlienGoal`, `HostileGoals` (Tasks 2, 1, 3).
- Produces:
  - `AcidSpitter extends AbstractEntity` — `public AcidSpitter(World world)`
  - `AlienIfrit extends AbstractEntity` — `public AlienIfrit(World world)`

**Behaviour spec — `AcidSpitter`:**
- A goal fires `net.minecraft.server.v1_12_R1.EntityPotion` at the target when within range and
  the cooldown has elapsed.
- Construct with
  `new EntityPotion(world, this, dx, dy, dz, potionStack)` where `dx, dy, dz` is the
  direction to the target.
- The potion item stack must carry a **splash** potion with the slowness effect. Build it with
  Bukkit's `ItemStack`/`PotionEffect` APIs and hand the NMS item to the constructor.
- Add the mob to the world with `world.addEntity(potion)`.
- Only fire when there is a clear line of sight — `mob.hasLineOfSight(target)`.
- Constants: range 16 blocks, cooldown 40 ticks, slowness amplifier 1, duration 60 ticks.
- The mob must keep its distance: give the goal a mutex bit so it does not run simultaneously
  with a melee goal. Since `installRanged` installs no melee goal, use
  `setMutexBits(2)` and set the same on nothing else.

**Behaviour spec — `AlienIfrit`:**
- A goal fires `new EntitySmallFireball(world, this, dx, dy, dz)` at the target on cooldown.
- That constructor calls `shooter.getBukkitEntity()` internally, which is safe because
  `CraftEntity.getEntity` dispatches on `instanceof` and yields a real `CraftZombie`.
- `world.addEntity(fireball)` after construction.
- Require line of sight, as above.
- Constants: range 20 blocks, cooldown 50 ticks, minimum range 4 (back off if closer).

Both goals must:
- Declare `setMutexBits(2)` in their constructor.
- Set `shouldStart()` to require a target within range.
- Reset their cooldown in `startExecuting()` and decrement it in `updateTask()`.
- Use `EntityLookHelper` to face the target before firing. Confirm the method name with
  `javap -p net.minecraft.server.v1_12_R1.EntityLookHelper`; the standard 1.12.2 API is
  `a(Entity, float, float)` for look-at and `a(float, float)` for angles.

- [ ] **Step 1: Create `AcidSpitGoal` and `FireballGoal`**

Both extend `AlienGoal`. Follow the structure of `MagmaBruteFireGoal` from Task 4 for
consistency: fields for the mob, range, and cooldown; `shouldStart()` gating on target
presence and range; `startExecuting()` resetting the cooldown; `updateTask()` decrementing and
firing when ready.

- [ ] **Step 2: Create `AcidSpitter` and `AlienIfrit`**

Each creates its firing goal inside `setupGoals()` — **not** in a field initialiser, per the
ordering bug found in Task 4 — and stores it in a non-final field:

```java
public class AlienIfrit extends AbstractEntity {

    private FireballGoal fireballGoal;

    public AlienIfrit(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.installRanged(this, 4.0D);
        this.fireballGoal = new FireballGoal(this);
        this.goalSelector.a(3, this.fireballGoal);
    }

}
```

- [ ] **Step 3: Compile**

Run: `./gradlew :event-plugin:compileJava`
Expected: PASS. Pay particular attention to the `EntityPotion` constructor and the
`EntityLookHelper` method names — both must match the spec's verified reference or be
re-verified with `javap`. Do not guess.

- [ ] **Step 4: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add acid spitter and alien ifrit mobs"
```

---

### Task 6: `EggThief`

The most complex mob: three phases, a countdown, and host callbacks.

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/EggTheftGoal.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/FleeGoal.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/EggThief.java`

**Interfaces:**
- Consumes: `AbstractEntity`, `AlienGoal`, `Stealable`, `StealableProvider` (Tasks 2, 1).
- Produces:
  - `EggThief extends AbstractEntity` — `public EggThief(World world)`
  - `EggTheftGoal extends AlienGoal` — `EggTheftGoal(EggThief thief, double searchRadius)`
  - `FleeGoal extends AlienGoal` — `FleeGoal(EggThief thief, double fleeDistance)`

**Behaviour spec:**

States, held as an enum on the mob: `HUNTING`, `FLEEING`, `FINISHED`.

1. **HUNTING** — `EggTheftGoal` asks `thief.getStealableProvider()` for the nearest
   `Stealable` within the search radius. If the provider is null, or returns empty, the goal
   does not run — **the thief must idle rather than throw.**
   On finding one, navigate to `stealable.getLocation()` with
   `navigation.a(x, y, z, speed)`. On arrival (within 1.5 blocks), call
   `provider.onStolen(stealable)`, record the carried stealable, switch to `FLEEING`, and
   multiply `GenericAttributes.MOVEMENT_SPEED` by `STEAL_SPEED_MULTIPLIER` (1.6).
2. **FLEEING** — `FleeGoal` picks a point away from the nearest player and navigates there.
   Start the countdown in the same transition.
3. **Countdown** — `tickAbilities()` decrements the remaining carry ticks. On reaching zero,
   call `provider.onExpired(carried)`, clear the carried stealable, set state `FINISHED`, and
   restore the original movement speed.
4. **Death while carrying** — override `onDeath(DamageSource)`; if a stealable is carried,
   call `provider.onDropped(carried, getBukkitLocation())`.

**Error handling:** every host callback must be wrapped so a throwing host cannot break the
mob's tick. Log the throwable through the plugin logger; do not swallow it silently.

**Constants:** `SEARCH_RADIUS = 24.0`, `STEAL_SPEED_MULTIPLIER = 1.6`,
`CARRY_DURATION_TICKS = 600` (30 seconds), `STEAL_REACH = 1.5D`, `FLEE_DISTANCE = 24.0`.

**State must persist across chunk unloads.** Override `a(NBTTagCompound)` (read) and
`b(NBTTagCompound)` (write) to store the state, the remaining ticks, and the stealable's
location. Always call `super` first. The `Stealable` handle cannot be serialised — on load,
reconstruct a `Stealable` with a null handle if a location is present, and document that the
host must tolerate a null handle in `onDropped` / `onExpired`.

- [ ] **Step 1: Create `FleeGoal`**

`shouldStart()` returns true when the thief is in `FLEEING`. `updateTask()` finds the nearest
`EntityHuman` via the mob's senses, computes a point `FLEE_DISTANCE` blocks away from it,
and calls `navigation.a(x, y, z, speed)`. Re-evaluate at most once every 20 ticks so the mob
does not jitter.

- [ ] **Step 2: Create `EggTheftGoal`**

`shouldStart()` returns true when the thief is in `HUNTING` and a stealable is available.
Hold the located `Stealable` in a field. `updateTask()` navigates toward it and triggers the
steal transition on arrival.

- [ ] **Step 3: Create `EggThief`**

Holds the state enum, the carried `Stealable`, the countdown, and both goals. Create both goals
inside `setupGoals()`. The thief is **not** installed with `HostileGoals.install(...)` — it
should not melee players while stealing. Give it only the theft and flee goals, plus
`PathfinderGoalFloat` so it can swim.

- [ ] **Step 4: Compile**

Run: `./gradlew :event-plugin:compileJava`
Expected: PASS.

- [ ] **Step 5: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add egg thief mob with steal-flee-carry loop"
```

---

### Task 7: Full verification and review

**Files:** none created.

- [ ] **Step 1: Build the module**

Run: `./gradlew :event-plugin:build`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 2: Build everything, to confirm nothing else broke**

Run: `./gradlew build`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Confirm no forbidden changes**

Run: `git diff --stat main...HEAD`
Expected: only files under `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/`
and the two `docs/superpowers/` files. Nothing in `mod/`, `event-mod/`, `plugin/`, `commons/`,
`event-commons/`. Confirm with `git status --short` that there are no stray files.

- [ ] **Step 4: Check that no new NMS entity class was introduced**

Every class under the new package must either extend `AbstractEntity`, `EntityZombie`, or
another existing registered NMS entity. `AbstractEntity` is the only new NMS entity type, and
it subclasses `EntityZombie`, which is registered. Grep for `EntityTypes` — there must be no
reference to it anywhere in the new code.

- [ ] **Step 5: Write the manual runtime checklist**

Runtime behaviour is unverified by automation. Add the checklist to the spec file
`docs/superpowers/specs/2026-09-29-custom-nms-mobs-design.md` under a new
"Manual Runtime Checklist" heading, covering at least:

- Spawn each mob via `new X(world)`, `applyProfile(AlienMobProfile.defaults())`, then
  `world.addEntity(mob)`.
- Confirm the mob is **visible** to a connected client and rendered with its Bedrock model.
- Confirm the mob does not catch fire under a sky-lit sky, and does not convert to a drowned.
- Magma brute: melee a player, confirm fire appears on the ground and is removed on schedule.
- Alien bruiser: melee a player, confirm a strong knockback and that the player's hunger
  drains faster than walking.
- Acid spitter: confirm a thrown potion applies slowness and damage at range.
- Alien ifrit: confirm fireballs spawn, travel, and ignite.
- Egg thief: with a `StealableProvider` registered, confirm it steals, flees faster, and that
  killing it drops the item via `onDropped`; then confirm the countdown calls `onExpired`.
- Egg thief with **no** provider: confirm it idles and logs nothing.
- Confirm a gun kill fires `onAlienDeath` with the shooting player, and that no loot or XP
  drops.

- [ ] **Step 6: Commit**

```sh
git add docs/superpowers/specs/2026-09-29-custom-nms-mobs-design.md
git commit -m "docs: add manual runtime checklist for custom NMS mobs"
```

---

## Self-Review

**Spec coverage:** every section of the spec maps to a task — foundation types (Task 1),
`AbstractEntity` and its overrides (Task 2), the shared goal set (Task 3), the two melee mobs
(Task 4), the two ranged mobs (Task 5), the egg thief (Task 6), and verification (Task 7).
`AlienMobProfile` is Task 1. All out-of-scope items (spawning, config, mod) are excluded by
Global Constraints and checked in Task 7 Step 3.

**Ordering bug found and corrected:** Task 4's Step 2 originally initialised a goal in a field
initialiser while `setupGoals()` — called from the constructor body — runs *before* field
initialisers execute. The plan documents the fix and restates the rule in Tasks 5 and 6.

**Type consistency:** `AlienMobProfile` is `@Data @Builder` with `defaults()`. `Stealable` has
`getLocation()` and `getHandle()`. `StealableProvider` and `AlienDeathListener` signatures are
fixed in Task 1 and used unchanged in Task 6 and Task 2 respectively.
