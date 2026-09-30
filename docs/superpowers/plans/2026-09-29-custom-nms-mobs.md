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
- **Never register a new `EntityTypes` id.** The client has no renderer for an unknown id and the mob would be invisible. A corollary: an unregistered subclass is **never chunk-serialised**, so do not write NBT overrides — they are dead code.
- **Custom ability goals take `AlienGoal.FREE_MUTEX_BIT` (8).** The goal selector tests the running-goal mask *before* it compares priorities, so colliding on bit 1–4 blocks a goal outright. Sharing a low bit is fine and is in fact how the thief serialises its own navigation.
- All five mobs extend `AbstractEntity`. Do not add a second NMS base class.
- Do **not** implement spawning, arena wiring, or config suppliers.
- Do **not** modify `event-mod`, or anything in `plugin/`, `commons/`, `mod/`, `event-commons/`.
- Do **not** modify the existing `game.entity.EntityService` or `game.entity.config.*`.
- Do **not** try to fix the pre-existing `:plugin` build break. It is owned by another module.
- All code, comments and Javadoc in English.
- Use Lombok (`@Getter`, `@Builder`, `@Data`) consistent with the existing codebase.
- Empty catch blocks and `System.out` are not acceptable; log through the plugin logger if logging is needed.

## Verification Command

There **is** test infrastructure in this repository — the `plugin` module declares
`org.junit.jupiter:junit-jupiter:5.11.4`, `org.junit.platform:junit-platform-launcher:1.11.4`,
`org.mockito:mockito-core:5.14.2` and `gg.cristalix:diamondpaper:1.4.16`, and `plugin/src/test`
contains 6 test classes. The `event-plugin` module has no test dependencies and an empty
`src/test/java`. (An earlier draft of this plan claimed there was none at all; that claim was wrong
and is retracted.)

Those `plugin` tests are **unrunnable at present**, because `:plugin` does not compile — see
[Build status](#build-status). NMS mobs additionally cannot be unit-tested without a live Minecraft
server, so a test task would not have been the right gate even if it built.

The gate that is actually available is **compilation of the new package against the real
`:event-plugin` compile classpath with JDK 25**, plus static verification of every NMS signature
and body against the server jar:

```sh
./gradlew :event-plugin:compileJava     # expected to FAIL — see Build status
```

Task 7 gives the exact `javac` invocation that replaces it. Run that after every task; it must
exit 0. Runtime behaviour is verified manually via the checklist in the spec's "Manual Runtime
Checklist" section.

## Build status

`./gradlew :event-plugin:compileJava` does **not** pass, for a reason entirely outside this plan:

```
plugin/src/main/java/dev/matswuuu/simulator/alien/AlienSimulatorModule.java:75: error: cannot find symbol
import dev.matswuuu.simulator.guide.GuideRequirementListener;
                                   ^
  symbol:   class GuideRequirementListener
  location: package dev.matswuuu.simulator.guide
```

The framework SNAPSHOT `dev.matswuuu.simulator:plugin:1.0.0-SNAPSHOT` renamed
`dev.matswuuu.simulator.guide.GuideRequirementListener` to
`GuideRequirementDelegateListener`, and the pre-existing `plugin` source still imports the old name
at line 75 and constructs it at line 188. Since `event-plugin` declares
`implementation(project(":plugin"))`, Gradle fails on `:plugin:compileJava` before it reaches any
new code.

**This is an open, unrelated break owned by the `:plugin` module. It is not part of this work and
was not fixed by it.** Until it is fixed separately, `./gradlew :event-plugin:build` and
`./gradlew build` cannot be used as a gate — see Task 7 for what replaces them.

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
import net.minecraft.server.v1_12_R1.PathfinderGoalSelector;

/**
 * Readable base over the obfuscated 1.12.2 goal API.
 *
 * <p>{@link PathfinderGoal#a()} is the only abstract method and is the one the vanilla goal
 * selector invokes directly. There is no named {@code shouldExecute()} in this fork, so a()
 * <em>must</em> be implemented and delegated to a readable name of our own.
 *
 * <p>shouldStart() also serves as the continuation predicate: PathfinderGoal.b() is
 * "return this.a()", and the selector re-evaluates it every tick for an already-running goal.
 * A goal that restarts on a transient failure must therefore not reset its cooldown here.
 */
public abstract class AlienGoal extends PathfinderGoal {

    /**
     * A mutex bit that no vanilla goal in this fork claims.
     */
    public static final int FREE_MUTEX_BIT = 8;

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

**Why `FREE_MUTEX_BIT` exists.** `PathfinderGoalSelector` rejects a candidate whose mutex bits
overlap the aggregate mask `g` of the *currently running* goals, and that mask is tested
**before** any priority comparison — so a bit collision blocks a goal outright, not merely in a
priority contest. The vanilla goals claim low, densely packed bits (verified constructor by
constructor in the spec's "Verified NMS reference"): `PathfinderGoalRandomStroll` = 1,
`PathfinderGoalMoveTowardsTarget` = 1, `PathfinderGoalLookAtPlayer` = 2,
`PathfinderGoalMeleeAttack` = 3, `PathfinderGoalRandomLookaround` = 3,
`PathfinderGoalFloat` = 4. Bit 8 is unclaimed, so any custom ability goal that must run
*alongside* the shared hostile set takes it.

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

Run the `javac` gate from Task 7 (the Gradle build cannot be reached — see
[Build status](#build-status)).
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
  - `protected Location getBukkitLocation()`

  There is deliberately **no** `setProfile`. Do not put a class-level `@Setter` on this class: a
  plain field setter would silently produce a mob with default attributes, no Bedrock model and no
  display name. `@Getter` plus the two explicit hook setters is the whole surface.

**Critical implementation notes — read before coding:**

`initAttributes()` is invoked from `EntityLiving`'s constructor and `r()` (goal registration)
from `EntityInsentient`'s constructor, both *during* `super(world)`. So:
- `r()` must install **no** goals. The constructor body does the real wiring, because at that
  point `goalSelector` and `targetSelector` have been created.
- `initAttributes()` may only set neutral constants.
- Per-mob tuning goes through `applyProfile`, which is called after construction.

`EntityZombie.setSize(float, float)` and `a(float)` are both `final`, so hitbox resizing is out
of scope. Do not attempt it.

`Entity.f(double, double, double)` is this fork's knockback method — it adds to `motX`/`motY`/`motZ`
and sets the `public boolean impulse` flag. It is **not** a rename of a vanilla `a(ddd)`: `Entity`
has no `a(double, double, double)` at all, and vanilla 1.12.2's knockback is `b(ddd)`.

- [ ] **Step 1: Create the class skeleton with lifecycle wiring**

```java
package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.alien.game.entity.hook.AlienDeathListener;
import dev.matswuuu.simulator.alien.game.entity.hook.StealableProvider;
import dev.matswuuu.simulator.alien.game.entity.hook.Stealable;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import lombok.Getter;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.EntityZombie;
import net.minecraft.server.v1_12_R1.GenericAttributes;
import net.minecraft.server.v1_12_R1.IAttribute;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;

@Getter                                     // no @Setter: see the note on setProfile above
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

**Divergence from the first draft — the host callback is contained.** The snippet above calls
`deathListener.onAlienDeath(..)` bare. The implementation wraps it, and must keep it wrapped:
`die()` is reached from `EntityLiving.damageEntity` *during the entity tick*, and the call runs
before `super.die(source)`. An uncontained throw therefore aborts the method before the dead flag
is ever set, so the mob is never removed and the same exception repeats every tick — an
undeletable mob plus a flooded console. Contain it, and always log the throwable rather than
swallowing it.

- [ ] **Step 3: Add vanilla zombie quirk suppression**

Append these overrides, then close the class with the final `}`.

**Daylight burning is gated on `p()`, not `dr()`.** This was verified with
`javap -classpath <diamondpaper jar> -p -c net.minecraft.server.v1_12_R1.EntityZombie` and is
recorded in full in the spec:

- `dr()` is `return this.bB;` — the drowned-conversion flag, whose only writer is `p(boolean)`.
  Overriding it to `false` does nothing at all.
- `p()` is `return true;` and **is** the daylight gate. It has exactly one call site, inside
  `EntityZombie.n()`, which gates on `World.D()`, `!isClientSide`, `!isBaby()`, `p()`, `aw()` and
  `World.h(BlockPosition)` before firing `EntityCombustEvent` → `setOnFire(int)`. Overriding it to
  `false` is therefore surgical.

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
    public boolean p() {
        // Daylight-burning gate, verified against diamondpaper-1.5.4.jar. Not dr().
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

Run the `javac` gate from Task 7 (the Gradle build cannot be reached — see
[Build status](#build-status)).
Expected: exit 0. If it fails on an NMS signature, check it against the verified reference at the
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
  `public static void installRanged(AbstractEntity mob)`.

All mobs are hostile to players. This centralises the vanilla goal wiring so the five mobs do
not each hand-assemble it.

Priorities follow `EntityZombie.r()`: float, attack, wander, look, and the target selector.

- [ ] **Step 1: Create `HostileGoals`**

```java
package dev.matswuuu.simulator.alien.game.entity.goal;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.PathfinderGoalFloat;
import net.minecraft.server.v1_12_R1.PathfinderGoalHurtByTarget;
import net.minecraft.server.v1_12_R1.PathfinderGoalLookAtPlayer;
import net.minecraft.server.v1_12_R1.PathfinderGoalMeleeAttack;
import net.minecraft.server.v1_12_R1.PathfinderGoalMoveTowardsTarget;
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
        mob.goalSelector.a(2, new PathfinderGoalMeleeAttack(mob, 1.0D, true));
        mob.goalSelector.a(7, new PathfinderGoalRandomStroll(mob, 1.0D));
        mob.goalSelector.a(8, new PathfinderGoalLookAtPlayer(mob, EntityHuman.class, 8.0F));
        mob.goalSelector.a(8, new PathfinderGoalRandomLookaround(mob));

        mob.targetSelector.a(1, new PathfinderGoalHurtByTarget(mob, true));
        mob.targetSelector.a(2, new PathfinderGoalNearestAttackableTarget<>(
                mob, EntityHuman.class, true));
    }

    /**
     * Installs hostile goals without melee; for mobs that attack at range.
     *
     * <p>Dropping the melee goal drops its approach with it, so this set installs
     * {@link PathfinderGoalMoveTowardsTarget} in the slot {@link #install(AbstractEntity)} gives
     * the melee attack. Without it a ranged mob acquires a target out to its 32-block follow range
     * and then never moves, because {@code PathfinderGoalRandomStroll} only picks a random nearby
     * point.
     */
    public static void installRanged(AbstractEntity mob) {
        mob.goalSelector.a(0, new PathfinderGoalFloat(mob));
        mob.goalSelector.a(2, new PathfinderGoalMoveTowardsTarget(mob, 1.0D, 8.0F));
        mob.goalSelector.a(7, new PathfinderGoalRandomStroll(mob, 1.0D));
        mob.goalSelector.a(8, new PathfinderGoalLookAtPlayer(mob, EntityHuman.class, 8.0F));
        mob.goalSelector.a(8, new PathfinderGoalRandomLookaround(mob));

        mob.targetSelector.a(1, new PathfinderGoalHurtByTarget(mob, true));
        mob.targetSelector.a(2, new PathfinderGoalNearestAttackableTarget<>(
                mob, EntityHuman.class, true));
    }
}
```

**Corrections to the first draft of this task:**

- `installRanged` takes **no** distance parameter. The firing range belongs to each mob's own firing
  goal, so the parameter was dropped rather than kept as a dead one.
- The class is `PathfinderGoalMoveTowardsTarget`, constructor
  `(EntityCreature, double speed, float range)`. There is **no** `PathfinderGoalMoveToTarget` in
  `diamondpaper-1.5.4.jar` — that name is a hallucination and will not compile.
- The `PathfinderGoalMeleeAttack` and the firing goal run **together**, not exclusively. The
  approach goal takes mutex bit 1 and the firing goals take
  `AlienGoal.FREE_MUTEX_BIT` (8), and `PathfinderGoalSelector.b(PathfinderGoalSelectorItem)` only
  applies the mutex test to a candidate that is not *strictly better* than a running goal — while
  `PathfinderGoal.isInterrupting()` is a hardcoded `true`, so the better-priority candidate is
  admitted outright. A ranged mob therefore shoots while it walks, exactly as a vanilla zombie
  walks while it swings. See the spec's "The selection rule, decoded".
- No casts to `EntityCreature` are needed: `AbstractEntity` extends `EntityZombie`, which extends
  `EntityMonster`, which extends `EntityCreature`.

- [ ] **Step 2: Compile**

Run the `javac` gate from Task 7 (the Gradle build cannot be reached — see
[Build status](#build-status)).
Expected: exit 0. No casts to `EntityCreature` are needed: `AbstractEntity` extends `EntityZombie`
which extends `EntityMonster` extends `EntityCreature`.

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
- Fire is placed on the air block that directly rests on ground, within `radius` of the target's
  position. Only air blocks whose supporting block is neither air nor liquid qualify, so solid
  terrain is never replaced and the effect stays a burning ground layer.
- Each planted block is stored as a long block key with an expiry tick, in a
  `Map<Long, Integer>`.
- `tickAbilities()` calls the goal's `expireFire()`, which removes expired entries and sets those
  blocks back to air — but only while the block is *still* fire, so a player's action in the
  meantime is not undone. Cleanup is driven from `tickAbilities()` rather than from the goal, so
  it keeps running while the goal is not the active task.
- Expose `getFireRadius()` and `getFireDurationTicks()` with sensible constants (radius 3,
  duration 200 ticks).
- Override `damageEntity(DamageSource, float)` to reject `DamageSource.FIRE` and
  `DamageSource.LAVA`, so the brute is fire-immune. Required, not optional — see the divergence
  note below.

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

Note that `org.bukkit.Material` is never imported at all on this class: the only `Material` in
play is the NMS one, so there is nothing to alias. (The first draft of this step showed an
`import org.bukkit.Material as BukkitMaterial;` line to "handle the collision" — that is not valid
Java and the collision does not exist.)

Structure:

- Fields: the `MagmaBrute`, the fire radius, the fire duration in ticks, a
  `Map<Long, Integer> placedFire` keyed by `BlockPosition.asLong()` with the expiry tick as value,
  and a cooldown counter.
- `shouldStart()`: return `true` when the brute is alive and has a target.
- `updateTask()`: on cooldown expiry, walk the block positions around the target within the
  radius, place fire on passable air at ground level only, record each with
  `getTicksLived() + duration`, and reset the cooldown.
- Expose `ignite(double x, double y, double z)`, which `MagmaBrute.B(Entity)` calls on every
  landed hit, and `expireFire()`, which the mob calls from `tickAbilities()`: for each entry whose
  expiry has passed, if the block is still fire, set it to air, then remove the entry.
- Declare `setMutexBits(AlienGoal.FREE_MUTEX_BIT)` in the constructor. Not a low bit: the selector
  tests the running-goal mask *before* it compares priorities, so colliding on bit 1, 2, 3 or 4
  blocks this goal outright. Running alongside melee is safe — both only write blocks.
- Expose nothing Bukkit-side. All block access is plain NMS.

**Verified block API** (`javap` on `diamondpaper-1.5.4.jar`):

```java
// net.minecraft.server.v1_12_R1.Block
public final IBlockData getBlockData();                 // the default state of the block

// net.minecraft.server.v1_12_R1.World
public boolean setTypeAndData(BlockPosition, IBlockData, int flags);   // also 4- and 5-arg
public IBlockData getType(BlockPosition);

// net.minecraft.server.v1_12_R1.Blocks
public static final BlockFire FIRE;   public static final Block AIR;
```

There is **no** `EnumBlockProperty`, **no** `Block.defaultBlockData(..)`, and **no**
`v1_12_R1.properties` package in this jar — the first draft of this step used
`Blocks.FIRE.defaultBlockData(EnumBlockProperty.AGE, 0)`, which does not compile. Use:

```java
IBlockData fire = Blocks.FIRE.getBlockData();
world.setTypeAndData(position, fire, 3);                 // bit 0 neighbours, bit 1 clients
// and on expiry, only while the block is still fire:
world.setTypeAndData(position, Blocks.AIR.getBlockData(), 3);
```

- [ ] **Step 2: Create `MagmaBrute`**

The goal must be created inside `setupGoals()`, not in a field initialiser — see the ordering note
below. The corrected shape:

```java
package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import dev.matswuuu.simulator.alien.game.entity.goal.MagmaBruteFireGoal;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.Entity;
import net.minecraft.server.v1_12_R1.World;

public class MagmaBrute extends AbstractEntity {

    private static final int FIRE_RADIUS = 3;
    private static final int FIRE_DURATION_TICKS = 200;
    private static final int FIRE_GOAL_PRIORITY = 3;

    // Not final and not initialised inline: setupGoals() assigns it, and that runs before
    // any field initialiser would. See the ordering note below.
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

    public int getFireRadius() {
        return FIRE_RADIUS;
    }

    public int getFireDurationTicks() {
        return FIRE_DURATION_TICKS;
    }

    @Override
    public boolean B(Entity target) {
        boolean hit = super.B(target);
        if (hit && this.fireGoal != null) {
            this.fireGoal.ignite(target.locX, target.locY, target.locZ);
        }
        return hit;
    }

    @Override
    protected void tickAbilities() {
        if (this.fireGoal != null) {
            this.fireGoal.expireFire();
        }
    }

    @Override
    public boolean damageEntity(DamageSource source, float amount) {
        // At melee range the brute stands inside the disc it just wrote, and EntityZombie.B
        // propagates fire to its victim too. Rejecting the damage covers both, and any unrelated
        // fire in the arena, without having to carve its own column out of the disc.
        if (source == DamageSource.FIRE || source == DamageSource.LAVA) {
            return false;
        }
        return super.damageEntity(source, amount);
    }

}
```

**Ordering bug found and corrected.** The first draft of this step declared
`private final MagmaBruteFireGoal fireGoal = new MagmaBruteFireGoal(this, …);` as a field
initialiser and then also used `fireGoal` from `setupGoals()`. That cannot work: `setupGoals()` is
called from the `AbstractEntity` **constructor body**, which runs *before* any subclass field
initialiser, so `fireGoal` is still `null` there. Create the goal inside `setupGoals()`, store it in
a non-final field, and null-check it in `B(Entity)` and `tickAbilities()`. Carry the same pattern
into every other mob: **never initialise a goal in a field initialiser, because `setupGoals()`
runs first.**

**Divergence from the first draft — the brute is fire-immune.** `damageEntity(DamageSource, float)`
is not in the original behaviour spec above, but the implementation adds it and it is required:
without it the brute burns to death in its own fire at melee range. Signature verified —
`public boolean damageEntity(DamageSource, float)` is declared on `Entity` and overridden
(non-`final`) by both `EntityZombie` and `EntityLiving`.

Note also what `super.B(target)` actually resolves to — see the spec's "Melee damage chain
(verified)". Reading the `EntityLiving.B` base body (`z(entity); return false;`) gives the false
impression that melee deals no damage, because `B` is overridden on both `EntityMonster` and
`EntityZombie` and virtual dispatch lands on `EntityZombie.B` → `EntityMonster.B`, which reads
`GenericAttributes.ATTACK_DAMAGE` and calls `Entity.damageEntity(..)`.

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

        // Entity.f(double, double, double) is this fork's knockback method: it adds to
        // motX/motY/motZ and sets the public boolean `impulse`. It is NOT a rename of a vanilla
        // a(ddd) — Entity has no a(double, double, double) at all.
        target.f(dx * KNOCKBACK_STRENGTH, 0.35D, dz * KNOCKBACK_STRENGTH);
    }

}
```

- [ ] **Step 4: Compile**

Run the `javac` gate from Task 7 (the Gradle build cannot be reached — see
[Build status](#build-status)).
Expected: exit 0.

- [ ] **Step 5: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add magma brute and alien bruiser mobs"
```

---

### Task 5: Ranged mobs — `AcidSpitter` and `AlienIfrit`

Both are the same shape: extend `AbstractEntity`, install `HostileGoals.installRanged(this)`,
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
- **The mob deals its own damage; the potion only carries the debuff.** `EntityPotion`'s only
  `damageEntity` call is inside `MobEffectList.applyInstantEffect`, which slowness never reaches.
  So apply `target.damageEntity(DamageSource.mobAttack(this), SHOT_DAMAGE)` explicitly, gated on
  the same range and line-of-sight check the shot uses.
- The potion item stack must carry a **splash** potion with the slowness effect. Build it with
  Bukkit's `ItemStack`/`PotionMeta`/`PotionEffect` APIs and convert per shot with
  `CraftItemStack.asNMSCopy(..)`, because a projectile is free to mutate the stack it was handed.
- Add the mob to the world with `world.addEntity(potion)`.
- Only fire when there is a clear line of sight — `mob.hasLineOfSight(target)`.
- Constants: range 16 blocks, cooldown 40 ticks, slowness amplifier 1, duration 60 ticks, shot
  damage 4.
- The mob must keep its distance: `HostileGoals.installRanged` gives it
  `PathfinderGoalMoveTowardsTarget`, so the approach is the shared set's job and the firing goal
  declares `setMutexBits(AlienGoal.FREE_MUTEX_BIT)`.

**Verified `EntityPotion` API.** The first draft of this task used
`new EntityPotion(world, this, dx, dy, dz, potionStack)`. **That constructor does not exist** in
`diamondpaper-1.5.4.jar`. The only overloads are:

```java
public EntityPotion(World);
public EntityPotion(World, EntityLiving, ItemStack);
public EntityPotion(World, double, double, double, ItemStack);
```

The `(World, EntityLiving, ItemStack)` overload delegates to
`EntityProjectile(World, EntityLiving)`, which records `shooter`, records
`projectileSource = shooter.getBukkitEntity()` and spawns the potion at
`(shooter.locX, shooter.locY + shooter.getHeadHeight() - 0.1, shooter.locZ)` — but leaves the
motion at **zero**. So `EntityProjectile.shoot(double, double, double, float, float)` is mandatory:

```java
EntityPotion potion = new EntityPotion(world, this, CraftItemStack.asNMSCopy(potionStack));
potion.shoot(dx, dy, dz, 1.5F, 1.0F);      // speed, inaccuracy
world.addEntity(potion);
```

Without the `shoot` call the potion drops straight down at the mob's feet.

**Behaviour spec — `AlienIfrit`:**
- A goal fires `new EntitySmallFireball(world, this, dx, dy, dz)` at the target on cooldown.
- That constructor calls `shooter.getBukkitEntity()` internally, which is safe because
  `CraftEntity.getEntity` dispatches on `instanceof` and yields a real `CraftZombie`. It also
  stores the direction via `setDirection(..)`, which is what drives the fireball's motion — **no
  `shoot(..)` call is needed here**, unlike the potion.
- `world.addEntity(fireball)` after construction.
- Require line of sight, as above.
- Constants: range 20 blocks, cooldown 50 ticks, minimum range 4.
- The minimum range is a **hold-fire, not a kite.** Nothing backs the ifrit away from a target that
  closes the distance: `PathfinderGoalRandomStroll` picks a random nearby point, which is wandering
  rather than retreating, and a genuine retreat goal would need a new goal class. Inside 4 blocks
  the ifrit stops shooting and stands there.

Both goals must:
- Declare `setMutexBits(AlienGoal.FREE_MUTEX_BIT)` in their constructor — **not** `setMutexBits(2)`.
  Bit 2 is `PathfinderGoalLookAtPlayer`'s, which the shared set installs on every mob, and
  `PathfinderGoalSelector` tests the running-goal mask *before* it compares priorities, so a
  collision blocks the firing goal outright. Bit 8 is claimed by no vanilla goal on this server and
  is exposed as `AlienGoal.FREE_MUTEX_BIT` for exactly this purpose.
- Set `shouldStart()` to require a target within range.
- **Initialise the cooldown in the field, never in `startExecuting()`.** `PathfinderGoal.b()` — the
  continuation check the selector runs on an already-running goal — delegates to `a()`, so
  `shouldStart()` doubles as the continuation predicate and is re-evaluated every tick. A target
  that dips behind one block for a single tick restarts the goal, and a `startExecuting()`-seeded
  cooldown would refill from zero on every such restart, letting a strafing player hold the mob at
  zero shots per second indefinitely.
- Use the mob's `lookController` to face the target before firing. The class is
  **`ControllerLook`, reached through the `public final ControllerLook lookController` field on
  `EntityInsentient` — there is no `EntityLookHelper` in this jar**, and no `a(float, float)`
  either:

  ```java
  // net.minecraft.server.v1_12_R1.ControllerLook
  public void a(Entity target, float yawSpeed, float pitchSpeed);
  public void a(double x, double y, double z, float yaw, float pitch);   // note: two doubles first
  public void a();                                    // the per-tick look tick
  ```

  Turning gradually never finishes the rotation before the shot has left, so the look call is
  cosmetic — the aim vector is what actually lands the projectile.
- Derive the eye from the position (`locY + 1.62`): there is no eye-position accessor on `Entity`
  in this fork.

- [ ] **Step 1: Create `AcidSpitGoal` and `FireballGoal`**

Both extend `AlienGoal`. Follow the structure of `MagmaBruteFireGoal` from Task 4 for
consistency: fields for the mob, range, and cooldown; `shouldStart()` gating on target
presence and range; `updateTask()` decrementing and firing when ready.

- [ ] **Step 2: Create `AcidSpitter` and `AlienIfrit`**

Each creates its firing goal inside `setupGoals()` — **not** in a field initialiser, per the
ordering bug found in Task 4 — and stores it in a non-final field:

```java
public class AlienIfrit extends AbstractEntity {

    private static final int FIREBALL_GOAL_PRIORITY = 3;

    private FireballGoal fireballGoal;

    public AlienIfrit(World world) {
        super(world);
    }

    @Override
    protected void setupGoals() {
        HostileGoals.installRanged(this);      // no distance parameter
        this.fireballGoal = new FireballGoal(this);
        this.goalSelector.a(FIREBALL_GOAL_PRIORITY, this.fireballGoal);
    }

    public FireballGoal getFireballGoal() {
        return this.fireballGoal;
    }

}
```

- [ ] **Step 3: Compile**

Run the `javac` gate from Task 7 (the Gradle build cannot be reached — see
[Build status](#build-status)). Expected: exit 0. Pay particular attention to the `EntityPotion`
constructor and the `ControllerLook` method names — both must match the verified signatures above
or be re-verified with `javap`. Do not guess.

- [ ] **Step 4: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add acid spitter and alien ifrit mobs"
```

---

### Task 6: `EggThief`

The most complex mob: a four-phase loop, a countdown, and host callbacks.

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
4. **Rest** — after `REST_TICKS` (40, i.e. two seconds) in `FINISHED`, go back to `HUNTING`, so
   one thief keeps stealing for the whole round instead of standing still after its first
   countdown. A thief that *died* stays `FINISHED` permanently.
5. **Death while carrying** — override `onDeath(DamageSource)`; if a stealable is carried,
   call `provider.onDropped(carried, getBukkitLocation())`.

**Error handling:** every host callback must be wrapped so a throwing host cannot break the
mob's tick. Log the throwable through the plugin logger; do not swallow it silently. The state,
the carried item and the movement speed must all be settled **before** the host is told, so a
throwing host cannot leave the thief carrying an item it has already been told is gone.

**Constants:** `SEARCH_RADIUS = 24.0`, `STEAL_SPEED_MULTIPLIER = 1.6`,
`CARRY_DURATION_TICKS = 600` (30 seconds), `STEAL_REACH = 1.5D`, `FLEE_DISTANCE = 24.0`,
`REST_TICKS = 40`.

**Nothing about a thief is persisted — the NBT overrides were written and then deleted as dead
code.** The first draft of this task said "State must persist across chunk unloads" and specified
`a(NBTTagCompound)` / `b(NBTTagCompound)` overrides. That is impossible, for a reason verified
against `diamondpaper-1.5.4.jar` and recorded in full in the spec's "Known platform constraint:
mobs are not persisted":

- `Entity.d(NBTTagCompound)` — the chunk-save entry — reads `getSaveID()` and returns `false`
  **without ever calling `save(tag)`** when it is `null`;
- `getSaveID()` is `final` and returns `getMinecraftKeyString()` → `getMinecraftKey()` →
  `EntityTypes.getKey(Entity)` → `getName(Class)` → `RegistryMaterials.b(Object)`, which is a
  plain `Map.get` and so only ever answers for a registered class;
- the class-hierarchy fallback that lets an unregistered subclass borrow its parent's *numeric* id
  (`InheritedRegistryMaterials.a(Class)`, the direction the spawn packet uses) has no counterpart
  in the *key* direction.

An `AbstractEntity` is an unregistered NMS subclass, so the write overrides could never have run.
Registering a real save id is rejected by the design, because the client has no renderer for an
unknown entity id and the mob would be invisible. The consequences belong to the host: it owns the
thief's lifecycle and must re-create it after a chunk unload; it must resolve a carried item
itself if the thief is removed while carrying, because no `onDropped` fires; and the speed boost
needs no restore across a reload, because a re-created thief starts from the profile's unboosted
speed.

- [ ] **Step 1: Create `FleeGoal`**

`shouldStart()` returns true when the thief is in `FLEEING`. `updateTask()` finds the nearest
`EntityHuman` via the mob's senses, computes a point `FLEE_DISTANCE` blocks away from it,
and calls `navigation.a(x, y, z, speed)`. Re-evaluate at most once every 20 ticks so the mob
does not jitter. Declare `setMutexBits(1)`.

- [ ] **Step 2: Create `EggTheftGoal`**

`shouldStart()` returns true when the thief is in `HUNTING` and a stealable is available.
Hold the located `Stealable` in a field. `updateTask()` navigates toward it and triggers the
steal transition on arrival. Declare `setMutexBits(1)`.

Sharing mutex bit 1 with `FleeGoal` and the wander goal is deliberate: all three drive
`navigation` directly, so two of them running at once means two path requests on the same tick and
a mob walking in two directions at once. Note the asymmetry — the selector applies the mutex test
to the goal trying to *start*, not to the one already running, so a strictly better priority
displaces the wander rather than coexisting with it. That is what lets the thief walk to an egg
(priority 1) and then run for its life (priority 2) instead of being dragged off course by the
wander (priority 3).

Note also that `NavigationAbstract.m()` is a **void no-op**, not an isDone check, and the boolean
path-complete candidates are `j()`, `o()` and `q()`. Leave path completion to the navigation
itself, which recomputes while the goal runs.

- [ ] **Step 3: Create `EggThief`**

Holds the state enum, the carried `Stealable`, the countdown, and both goals. Create both goals
inside `setupGoals()`. The thief is **not** installed with `HostileGoals.install(...)` — it
should not melee players while stealing, and must not acquire a target at all. That also rules
out the melee, look-at and wander goals `HostileGoals` brings with it, which is why the wander is
installed by hand: `PathfinderGoalFloat` at priority 0, the theft goal at 1, the flee goal at 2,
and `PathfinderGoalRandomStroll` at 3. `PathfinderGoalFloat` keeps bit 4 and runs alongside all
three, so a thief that falls into water swims instead of sinking.

- [ ] **Step 4: Compile**

Run the `javac` gate from Task 7 (the Gradle build cannot be reached — see
[Build status](#build-status)). Expected: exit 0.

- [ ] **Step 5: Commit**

```sh
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity
git commit -m "feat(event-plugin): add egg thief mob with steal-flee-carry loop"
```

---

### Task 7: Full verification and review

**Files:** none created.

- [ ] **Step 1: Compile the new package — the real gate**

`./gradlew :event-plugin:build` and `./gradlew build` are **expected to FAIL**, and both failures
are the unrelated `:plugin` break described in [Build status](#build-status). Do not read either
failure as a result of this work, and do not try to fix that break here — it is owned by the
`:plugin` module.

The gate that actually works is compiling the new package directly against the classpath Gradle
resolves for `:event-plugin`'s `main` source set, with JDK 25:

```sh
# Print the resolved compile classpath without touching any tracked build file.
cat > /tmp/init.gradle <<'EOF'
allprojects {
    tasks.register("printCompileCp") {
        doLast {
            new File("/tmp/ep-cp.txt").text = sourceSets.main.compileClasspath.asPath
        }
    }
}
EOF
./gradlew --offline -I /tmp/init.gradle :event-plugin:printCompileCp

LOMBOK=$(tr ':' '\n' < /tmp/ep-cp.txt | grep -i lombok | head -1)
{ find event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity -name '*.java'; } \
    > /tmp/srcs.txt
printf -- '-cp\n"%s:%s"\n' "$(cat /tmp/ep-cp.txt)" "$LOMBOK" > /tmp/javac.args
cat /tmp/srcs.txt >> /tmp/javac.args

javac -proc:full -nowarn -d /tmp/ep-out @/tmp/javac.args
```

Expected: **exit 0**. This is what was actually run, and the new package compiles clean against
the real `diamondpaper-1.5.4.jar` and the real framework SNAPSHOTs. Note that
`event-plugin/…/game/entity/EntityService.java` and `…/game/entity/config/*.java` are pre-existing
files in the same package and must be included in the source list.

- [ ] **Step 2: Statically verify every NMS signature and body**

Every `javap` claim in the spec's "Verified NMS reference" was checked against
`diamondpaper-1.5.4.jar` with `javap -p`, and every method *body* the design leans on with
`javap -p -c`. Re-verify anything you change. This pass is what found roughly twenty factual
errors in the first draft of the spec — including a `dr()`/`p()` mix-up, a non-existent
`EntityPotion` constructor, a non-existent `EntityLookHelper` class, a non-existent
`PathfinderGoalMoveToTarget` class, a non-existent `EnumBlockProperty`, and a `getHeadHeight()`
return type of `double` instead of `float`.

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

- [ ] **Step 5: Confirm no goal claims a low mutex bit**

The vanilla set claims bits 1–4 densely. Any custom ability goal that must run *alongside* it has
to take `AlienGoal.FREE_MUTEX_BIT` (8). Grep for `setMutexBits` in the new package and check every
value: a custom goal on a bit the shared set already claims is blocked outright by the
`PathfinderGoalSelector` mask test, which runs before any priority comparison.

- [ ] **Step 6: Note the two deployment constraints in the spec**

`PaperConfig.betterPathfinders` and the `fromMobSpawner` early return in
`EntityInsentient.doTick()` both silently disable all five mobs. They are recorded under
"Deployment constraints" in the spec. Confirm nothing in the new code depends on either, and that
the mobs are only ever built by the host via `world.addEntity(mob)`.

- [ ] **Step 7: Write the manual runtime checklist**

Runtime behaviour is unverified by automation — there is no test infrastructure for this package,
and NMS mobs cannot be unit-tested without a live server. The checklist lives in the spec file
`docs/superpowers/specs/2026-09-29-custom-nms-mobs-design.md` under the "Manual Runtime
Checklist" heading. It covers construction via `new X(world)` → `applyProfile(defaults())` →
`world.addEntity(mob)`, client visibility and the Bedrock model, daylight and drowned immunity,
per-mob ability behaviour, the gun-kill `onAlienDeath` path, host-callback robustness, and the
expected disappear-on-chunk-unload.

- [ ] **Step 8: Commit**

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

**Factual errors found and corrected in this plan during the post-implementation verification
pass** (all confirmed against `diamondpaper-1.5.4.jar`):

| Claim in the first draft | Reality |
|---|---|
| "no test infrastructure in this repository" | the `plugin` module has JUnit 5.11.4, Mockito 5.14.2, a platform launcher and 6 test classes; they are blocked by the `:plugin` build break, not absent |
| `./gradlew :event-plugin:build` / `./gradlew build` → BUILD SUCCESSFUL | both fail on the unrelated `:plugin` break; the real gate is a direct `javac` against the resolved `:event-plugin` compile classpath |
| `dr()` is the daylight-burn predicate | `dr()` returns the `bB` drowned flag; `p()` is the daylight gate |
| `EntityPotion(World, EntityLiving, double, double, double, ItemStack)` | does not exist; use `(World, EntityLiving, ItemStack)` plus `shoot(dx,dy,dz,speed,inaccuracy)` |
| `EntityLookHelper` with `a(float, float)` | no such class; use `ControllerLook` via `lookController`, and its angle setter is `a(double,double,double,float,float)` |
| `Blocks.FIRE.defaultBlockData(EnumBlockProperty.AGE, 0)` | neither `EnumBlockProperty` nor `defaultBlockData` exists; use `Blocks.FIRE.getBlockData()` |
| `Entity.f(ddd)` is a renamed vanilla `a(ddd)` | `Entity` has no `a(ddd)`; vanilla's knockback is `b(ddd)`; `impulse` is a `public boolean` |
| `installRanged(mob, preferredDistance)` installs no approach goal | the parameter is dead and was dropped; `PathfinderGoalMoveTowardsTarget` is installed in the melee slot, and the class is `MoveTowardsTarget`, not `MoveToTarget` |
| `setMutexBits(2)` for the firing goals | bit 2 is `PathfinderGoalLookAtPlayer`'s and is tested before priorities; use `AlienGoal.FREE_MUTEX_BIT` (8) |
| "reset their cooldown in `startExecuting()`" | `shouldStart()` doubles as the per-tick continuation predicate, so a re-seeded cooldown can be held at zero by strafing; seed it in the field |
| "State must persist across chunk unloads" via NBT overrides | an unregistered NMS subclass has no save id, so the overrides are dead code; the host owns the lifecycle and the carried item |
| `NavigationAbstract.m()` is an isDone check | `m()` is a `void` no-op; `o()` is the useful path-complete check |
| `import org.bukkit.Material as BukkitMaterial;` | not valid Java; the collision does not exist because Bukkit's `Material` is never imported on that class |
| the acid potion deals damage | `EntityPotion` never damages for a slowness effect; the goal applies `DamageSource.mobAttack` itself |
| the ifrit "backs off" inside its minimum range | nothing retreats; the minimum range is a hold-fire only |
