# Star Expedition Tower Defense Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a configurable, HP-bearing tower to the `star-expedition` event that aliens attack while players protect it; when the tower falls, every player keeps only a configured percentage of their points and the event ends immediately.

**Architecture:** A `TowerEntity` wraps a resizable `MAGMA_CUBE` and acts as a stationary health-bearing objective. A new `AlienTargetGoal` becomes the *only* goal on the NMS mobs' `targetSelector`, owning the whole priority ladder (retaliate → tower → nearest player) because the vanilla target goals cannot be out-prioritised. `AlienSpawnService` spawns the existing NMS mobs from config and awards points per kill through the already-provided `AlienDeathListener`. `TowerService` owns the tower lifecycle and applies the points haircut, which `EventLifecycleService.end()` then ships without any change to `simulator-core`.

**Tech Stack:** Java 25, Bukkit/Paper (`gg.cristalix:diamondpaper`), NMS `net.minecraft.server.v1_12_R1`, Lombok, Jackson (`tools.jackson`), `jakarta.validation`, Wada (client visuals), Gradle.

**Spec:** `docs/superpowers/specs/2026-10-03-star-expedition-tower-defense-design.md` — the plan argues from the spec, so read it first. Every NMS claim in this plan was verified against `/home/matswuuu/IdeaProjects/cristalix/paper/net/minecraft/server/v1_12_R1/*.java`.

## Global Constraints

- **Never modify `HostileGoals.install(mob)` or `HostileGoals.installRanged(mob)`.** They are used by `galactic-boss`; changing them risks a shipped event. Add new methods only.
- **`setSize` must be called before the max-health write.** `EntitySlime.setSize(int, boolean)` sets `maxHealth = i * i` and `movementSpeed = 0.2 + 0.1 * i`.
- **Goals created in `setupGoals()` cannot hold a tower reference.** `setupGoals()` runs from the `AbstractEntity` constructor body, before subclass field initialisers. Use a `Supplier`.
- **Never re-seed a cooldown or timer inside `startExecuting()`.** `AlienGoal.a()` delegates to `shouldStart()`, and `PathfinderGoal.b()` also delegates to `a()`, so `shouldStart()` doubles as the continuation predicate.
- **Do not add a second goal to `targetSelector`.** `PathfinderGoalNearestAttackableTarget` and `PathfinderGoalHurtByTarget` both have mutex mask `0` (never call `setMutexBits`) and `PathfinderGoalTarget.b()` re-asserts `setGoalTarget` every tick. They cannot be blocked at any priority and will silently defeat any tower goal.
- **Do not use `AlienGoal.FREE_MUTEX_BIT` (8) for `AlienTargetGoal`.** That bit exists so ability goals can run alongside movement goals on `goalSelector`. `AlienTargetGoal` is alone on `targetSelector`.
- **Comments, Javadoc, commit messages and YAML keys in English.** Existing config values (display names) stay Russian.
- **`event-plugin` sets `compileJava { dependsOn("clean") }`.** Every compile is a full rebuild; expect it to be slow. Do not run it in a tight loop.
- Config classes use **Lombok `@Data` + `jakarta.validation` only**. No Jackson annotations on config classes.
- The config repo is a **separate repository** at `/home/matswuuu/IdeaProjects/cristalix/simulators/configs`. It needs its own commit.

## Testing Reality

`event-plugin` has **no `src/test` and no test dependencies**. Tasks 1 and 4 add real JUnit tests for the two genuinely pure units (`keptPoints`, `toProfile`). Tasks 2, 3, 5, 6, 7 are NMS/Bukkit/Wada code with **no unit-test harness possible** — they are gated on `./gradlew :event-plugin:compileJava` passing plus a documented manual runtime checklist. This mirrors the existing `docs/superpowers/plans/2026-09-29-custom-nms-mobs.md`. Do not write mock-based tests against NMS classes; they cannot be instantiated outside a live server.

---

### Task 1: Test harness, config classes, and the points penalty

**Files:**
- Modify: `event-plugin/build.gradle.kts` (add `testImplementation` / `testRuntimeOnly`)
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/config/StarExpeditionConfig.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/config/TowerConfig.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerRewards.java`
- Test: `event-plugin/src/test/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerRewardsTest.java`

**Interfaces:**
- Consumes: nothing (first task).
- Produces:
  - `TowerConfig` — Lombok `@Data`, getters used by every later task: `getDisplayName()`, `getSpawnPoint()`, `getEntityType()`, `getHitboxSize()`, `getMaxHealth()`, `getModelDisplay()`, `getSpawnDuration()`, `getInvulnerableDuration()`, `getLostPointsPercent()`.
  - `StarExpeditionConfig` — `@Data`, `getPointsPerAlien()`.
  - `TowerRewards.keptPoints(int points, int lostPointsPercent) -> int` — `public static`.

- [ ] **Step 1: Add the test dependencies**

In `event-plugin/build.gradle.kts`, inside `dependencies { ... }`, after the `event-plugin` dependency block, add:

```kotlin
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
```

Do **not** add Mockito or DiamondPaper — nothing here needs them, and `plugin/build.gradle.kts` only needs them because it mocks the player hierarchy.

Then add the test-framework block to the existing `tasks { ... }` section, matching
`plugin/build.gradle.kts`. **This is required, not optional:** without it Gradle defaults to JUnit 4,
discovers no tests, and reports `No tests found for given includes` — so every test task below would
report success having run nothing.

```kotlin
    test {
        useJUnitPlatform()
    }
```

- [ ] **Step 2: Write the failing test**

Create `event-plugin/src/test/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerRewardsTest.java`:

```java
package dev.matswuuu.simulator.alien.starexpedition.tower;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TowerRewardsTest {

    @Test
    @DisplayName("a zero percent penalty wipes the score entirely")
    void zeroPercentKeepsNothing() {
        assertEquals(0, TowerRewards.keptPoints(1000, 0));
    }

    @Test
    @DisplayName("a hundred percent penalty leaves the score untouched")
    void fullPercentKeepsEverything() {
        assertEquals(1000, TowerRewards.keptPoints(1000, 100));
    }

    @Test
    @DisplayName("a player who has scored nothing is unaffected")
    void zeroPointsStayZero() {
        assertEquals(0, TowerRewards.keptPoints(0, 50));
    }

    @ParameterizedTest(name = "{0} points at {1}% keeps {2}")
    @CsvSource({
            "1000, 50, 500",
            "999,  50, 500",   // 499.5 rounds up
            "997,  50, 499",   // 498.5 rounds up to 499 under Math.round
            "10,   33, 3",     // 3.3 rounds to 3
            "10,   35, 4",     // 3.5 rounds up
            "7,    100, 7",
    })
    @DisplayName("the haircut is proportional and rounds half up")
    void proportionalRounding(int points, int percent, int expected) {
        assertEquals(expected, TowerRewards.keptPoints(points, percent));
    }

    @Test
    @DisplayName("a score is never driven negative by rounding")
    void neverNegative() {
        assertEquals(0, TowerRewards.keptPoints(1, 1));
    }
}
```

The two fractional rows pin `Math.round` (HALF_UP) semantics precisely. `999 * 0.5 = 499.5 -> 500`; `997 * 0.5 = 498.5 -> 499`. Both round up, which is what the test asserts.

- [ ] **Step 3: Run the test to verify it fails**

Run: `./gradlew :event-plugin:test --tests '*TowerRewardsTest' --console=plain`

Expected: compilation failure — `cannot find symbol: class TowerRewards`.

- [ ] **Step 4: Implement `TowerRewards`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerRewards.java`:

```java
package dev.matswuuu.simulator.alien.starexpedition.tower;

/**
 * The score arithmetic for losing the tower.
 *
 * <p>Kept apart from {@link TowerService} so it carries no Bukkit, Wada or arena state: this is
 * the one part of the tower feature that can be reasoned about, and tested, without a running
 * server.
 */
public final class TowerRewards {

    private TowerRewards() {
    }

    /**
     * The score a player is left with once the tower has fallen.
     *
     * <p>A percentage rather than a fraction, because the rule the players are told is "the tower
     * fell, you keep N% of your points" and {@code 50} is unambiguous where {@code 0.5} would not
     * be. Rounds half up, and clamps to {@code [0, points]}: the lower bound so a rounding
     * artefact can never hand out a negative score, the upper so a percent above 100 — which
     * validation rejects but a hand-built config could still carry — can never award more than the
     * player had.
     *
     * @param points            the score the player held when the tower fell
     * @param lostPointsPercent the percentage of that score to keep, 0 to 100
     * @return the score to keep
     */
    public static int keptPoints(int points, int lostPointsPercent) {
        long kept = Math.round(points * (double) lostPointsPercent / 100.0D);
        return (int) Math.max(0L, Math.min(points, kept));
    }
}
```

- [ ] **Step 5: Run the test to verify it passes**

Run: `./gradlew :event-plugin:test --tests '*TowerRewardsTest' --console=plain`

Expected: `BUILD SUCCESSFUL`, all 10 test cases pass (4 `@Test` + 6 `@ParameterizedTest` rows).

- [ ] **Step 6: Create `TowerConfig`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/config/TowerConfig.java`:

```java
package dev.matswuuu.simulator.alien.starexpedition.tower.config;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.bukkit.entity.EntityType;

import java.time.Duration;

/**
 * The tower the aliens march on.
 *
 * <p>Binds from {@code simulator.event.starExpedition.tower}. A percentage is used for
 * {@code lostPointsPercent} rather than the fraction convention of {@code HydraConfig}, so that
 * the configured number reads the same way the in-game message states the rule.
 */
@Data
public class TowerConfig {

    @NotBlank
    private String displayName;
    @NotBlank
    private String spawnPoint = "tower";
    @NotNull
    private EntityType entityType = EntityType.MAGMA_CUBE;
    @Positive
    private int hitboxSize = 4;
    @Positive
    private double maxHealth = 1000.0D;
    @NotNull
    private EntityModelDisplay modelDisplay;
    @NotNull
    private Duration spawnDuration;
    @NotNull
    private Duration invulnerableDuration;
    @Min(0)
    @Max(100)
    private int lostPointsPercent = 50;

}
```

- [ ] **Step 7: Create `StarExpeditionConfig`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/config/StarExpeditionConfig.java`:

```java
package dev.matswuuu.simulator.alien.starexpedition.config;

import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/**
 * Event-wide scoring for star-expedition.
 *
 * <p>Binds from {@code simulator.event.starExpedition}. Deliberately separate from
 * {@link dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig}: a kill is worth
 * points whether or not a tower exists, so the reward for killing one does not belong to the
 * tower that happens to be the loss condition.
 */
@Data
public class StarExpeditionConfig {

    @PositiveOrZero
    private int pointsPerAlien = 1;

}
```

- [ ] **Step 8: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 9: Commit**

```bash
git add event-plugin/build.gradle.kts \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/config/StarExpeditionConfig.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/config/TowerConfig.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerRewards.java \
  event-plugin/src/test/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerRewardsTest.java
git commit -m "feat(star-expedition): add the tower config and the points penalty"
```

---

### Task 2: `TowerEntity` — a spawnable, damageable objective

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerEntity.java`

**Interfaces:**
- Consumes: `TowerConfig` (Task 1).
- Produces:
  - `static TowerEntity spawn(TowerConfig config, Location location)`
  - `LivingEntity getEntity()`
  - `boolean isAlive()`
  - `double getHealthFraction()`
  - `double getMaxHealth()`
  - `void damage(double amount)`
  - `void allowDamage()`
  - `void remove()`

No unit test is possible — this constructs a Bukkit entity. Gated on compile plus the manual checklist in Task 8.

- [ ] **Step 1: Create `TowerEntity`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerEntity.java`:

```java
package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Slime;

/**
 * The physical tower: a stationary, damageable objective wearing a Bedrock model.
 *
 * <p>Modelled on {@code HydraEntity}. The duplication is deliberate — extracting a shared base
 * would put the shipped galactic-boss event in the blast radius of this feature for no functional
 * gain. Merging the two is a worthwhile follow-up.
 *
 * <p>A {@code Slime} is used rather than a zombie because {@code Entity#setSize} is {@code final}
 * on {@code EntityZombie}, so a zombie's hitbox cannot be resized at all.
 */
@Getter
public class TowerEntity {

    private final LivingEntity entity;

    private TowerEntity(LivingEntity entity) {
        this.entity = entity;
    }

    /**
     * Spawns the tower at {@code location}, invulnerable and at full health.
     *
     * @param config   the tower tuning
     * @param location where to place it
     * @return the spawned tower
     * @throws IllegalStateException if the configured entity type is not a living entity
     */
    public static TowerEntity spawn(TowerConfig config, Location location) {
        Entity spawned = location.getWorld().spawnEntity(location, config.getEntityType());
        if (!(spawned instanceof LivingEntity living)) {
            spawned.remove();
            throw new IllegalStateException(
                    "Tower entity type must be a living entity: " + config.getEntityType());
        }

        // ORDER MATTERS. EntitySlime.setSize writes maxHealth = size * size and
        // movementSpeed = 0.2 + 0.1 * size, so it has to run before the health attributes are
        // applied below, or the configured maxHealth is silently discarded.
        if (living instanceof Slime slime) {
            slime.setSize(Math.max(1, config.getHitboxSize()));
        }

        living.setAI(false);
        living.setRemoveWhenFarAway(false);
        living.setSilent(true);
        living.setFallDistance(0);

        living.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(config.getMaxHealth());
        living.setHealth(config.getMaxHealth());

        // The spawn animation window is the reason the tower cannot be hit while it arrives.
        living.setInvulnerable(true);

        ModelDisplayUtils.applyModel(living, config.getModelDisplay());
        return new TowerEntity(living);
    }

    /**
     * Ends the invulnerable arrival window.
     */
    public void allowDamage() {
        entity.setInvulnerable(false);
    }

    public boolean isAlive() {
        return !entity.isDead() && entity.isValid() && entity.getHealth() > 0;
    }

    public double getMaxHealth() {
        return entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
    }

    public double getHealthFraction() {
        double max = getMaxHealth();
        return max <= 0 ? 0 : Math.clamp(entity.getHealth() / max, 0, 1);
    }

    public void damage(double amount) {
        if (!isAlive() || amount <= 0) {
            return;
        }
        entity.damage(amount);
    }

    public void remove() {
        entity.remove();
    }

}
```

- [ ] **Step 2: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Commit**

```bash
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerEntity.java
git commit -m "feat(star-expedition): add the tower entity"
```

---

### Task 3: `AlienTargetGoal` — the single goal that owns targeting

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/hook/AlienDamageListener.java`
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/AlienTargetGoal.java`
- Modify: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AbstractEntity.java` (add `damageListener` field, setter, and a `damageEntity` override)
- Modify: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/HostileGoals.java` (add `installTowerTargeting`)

**Interfaces:**
- Consumes: `AbstractEntity`, `AlienGoal` (both existing).
- Produces:
  - `AlienDamageListener.onAlienDamaged(AbstractEntity alien, EntityHuman attacker)`
  - `AlienTargetGoal(AbstractEntity mob, Supplier<? extends EntityLiving> towerSupplier)` — also implements `AlienDamageListener`.
  - `HostileGoals.installTowerTargeting(AbstractEntity mob, Supplier<? extends EntityLiving> towerSupplier)`

- [ ] **Step 1: Create `AlienDamageListener`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/hook/AlienDamageListener.java`:

```java
package dev.matswuuu.simulator.alien.game.entity.hook;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.EntityHuman;

/**
 * Notified when an alien mob takes damage, so the hosting event can react.
 *
 * <p>The attacker is read from {@link net.minecraft.server.v1_12_R1.EntityDamageSource#getEntity()}
 * and narrowed to {@link EntityHuman}, so it is {@code null} for environmental damage.
 *
 * <p>This exists rather than a direct read of the mob's built-in "last hurt by" state because
 * that field is an obfuscated NMS internal this repository does not otherwise depend on, and the
 * one consumer needs a timeout it controls.
 */
public interface AlienDamageListener {

    void onAlienDamaged(AbstractEntity alien, EntityHuman attacker);

}
```

- [ ] **Step 2: Wire the hook into `AbstractEntity`**

In `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AbstractEntity.java`:

Add the import `dev.matswuuu.simulator.alien.game.entity.hook.AlienDamageListener` and
`net.minecraft.server.v1_12_R1.EntityDamageSource`.

Add the field next to `deathListener`:

```java
    private AlienDamageListener damageListener;
```

Add the setter directly after `setDeathListener`:

```java
    /**
     * @param damageListener notified when this mob takes damage from a player, or {@code null} for
     *                       no notification
     */
    public void setDamageListener(AlienDamageListener damageListener) {
        this.damageListener = damageListener;
    }
```

Add this override directly after `applyProfile`:

```java
    /**
     * Reports player-inflicted damage to the {@link AlienDamageListener}, then defers.
     *
     * <p>Safe to place here rather than in each mob: {@code MagmaBrute} overrides
     * {@code damageEntity} but delegates to {@code super}, so a single override on this base
     * covers every subclass regardless of how they filter their own damage.
     */
    @Override
    public boolean damageEntity(DamageSource source, float amount) {
        boolean damaged = super.damageEntity(source, amount);
        if (damaged && damageListener != null
                && source instanceof EntityDamageSource damage
                && damage.getEntity() instanceof EntityHuman attacker) {
            damageListener.onAlienDamaged(this, attacker);
        }
        return damaged;
    }
```

- [ ] **Step 3: Create `AlienTargetGoal`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/AlienTargetGoal.java`:

```java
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
 *   <li>{@code PathfinderGoalNearestAttackableTarget} and {@code PathfinderGoalHurtByTarget}
 *       never call {@code setMutexBits}, so their mask is the {@code PathfinderGoal} default of
 *       {@code 0}.</li>
 *   <li>{@code PathfinderGoalSelector.a(item, item2)} tests {@code (h() & h()) == 0} — a mutex
 *       test, not a priority test. A mask of {@code 0} overlaps nothing, so neither goal can be
 *       blocked by any other goal at any priority.</li>
 *   <li>{@code PathfinderGoalTarget.b()} — the continuation predicate — ends in
 *       {@code setGoalTarget(...)}. The selector calls {@code b()} on every running goal every
 *       tick, so a surviving vanilla goal re-asserts itself as the target forever.</li>
 * </ul>
 *
 * <p>Leaving either vanilla goal installed alongside a tower goal therefore fails <em>silently</em>:
 * the aliens never touch the tower and nothing is logged.
 *
 * <p>Because this class is the only goal on {@code targetSelector}, it deliberately does not claim
 * {@link AlienGoal#FREE_MUTEX_BIT}: that bit exists so ability goals can run alongside the shared
 * movement set on {@code goalSelector}, and a lone target goal has no business sharing a bit.
 *
 * <p>It implements {@link AlienDamageListener} itself so that retaliation state lives next to the
 * logic that consumes it.
 */
public class AlienTargetGoal extends AlienGoal implements AlienDamageListener {

    /**
     * How long a mob keeps chasing the player who last hit it, in ticks. Five seconds: long enough
     * for a player to peel a mob off the tower by trading hits, short enough that the mob returns to
     * the objective instead of following one player across the map.
     */
    private static final int RETALIATION_TICKS = 100;

    /**
     * How often, in ticks, the nearest-player search runs. Matches the vanilla
     * {@code PathfinderGoalNearestAttackableTarget} default of 10.
     */
    private static final int PLAYER_SEARCH_INTERVAL = 10;

    private final AbstractEntity mob;
    private final Supplier<? extends EntityLiving> towerSupplier;

    private EntityHuman retaliateAgainst;
    private int retaliationTicksLeft;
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
    }

    @Override
    public void onAlienDamaged(AbstractEntity alien, EntityHuman attacker) {
        this.retaliateAgainst = attacker;
        this.retaliationTicksLeft = RETALIATION_TICKS;
    }

    @Override
    public boolean shouldStart() {
        // Decrementing here rather than in updateTask() is deliberate: shouldStart() is reached
        // every tick for a running goal via PathfinderGoal.b(), whether or not the goal is the one
        // currently being ticked, so the retaliation window cannot get stuck open.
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
        if (tower != null && isInRange(tower)) {
            return tower;
        }

        return nearestPlayer();
    }

    private boolean isInRange(EntityLiving candidate) {
        double range = mob.getAttributeMap().a(GenericAttributes.FOLLOW_RANGE).getValue();
        return candidate.isAlive() && mob.h(candidate) <= range * range;
    }

    private EntityLiving nearestPlayer() {
        if (searchCooldown > 0) {
            searchCooldown--;
            return null;
        }
        searchCooldown = PLAYER_SEARCH_INTERVAL;

        double range = followRange();
        List<Entity> candidates = mob.world.getEntities(
                mob, mob.getBoundingBox().grow(range, 4.0D, range));
        EntityLiving best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity candidate : candidates) {
            if (!(candidate instanceof EntityHuman player)) {
                continue;
            }
            if (!player.isAlive() || player.abilities.isInvulnerable) {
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

    private double followRange() {
        return mob.getAttributeMap().a(GenericAttributes.FOLLOW_RANGE).getValue();
    }
}
```

The world query is `World.getEntities(Entity, AxisAlignedBB)`, verified present at
`World.java:2639`. Do **not** substitute `PathfinderGoalNearestAttackableTarget` or a
`World.getEntitiesByClass` call with a predicate argument — the first reintroduces exactly the bug
this class exists to remove, and the second is not present in this fork's decompiled `World`.

- [ ] **Step 4: Add `installTowerTargeting` to `HostileGoals`**

In `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/HostileGoals.java`,
add the import `net.minecraft.server.v1_12_R1.EntityLiving` and `java.util.function.Supplier`, then
add this method as the last member of the class:

```java
    /**
     * Replaces the whole target goal set with a single {@link AlienTargetGoal}, for events where
     * aliens march on a structure instead of hunting players.
     *
     * <p>The movement goals from {@link #install(AbstractEntity)} are left alone; only
     * {@code targetSelector} is cleared. Calling this on a mob built by
     * {@link EggThief}, whose {@code setupGoals()} installs no target goals at all, would silently
     * turn a thief into a tower attacker — callers must skip mobs with an empty target selector.
     *
     * @param mob           the mob to steer
     * @param towerSupplier supplies the structure to attack, or {@code null} when there is none
     */
    public static void installTowerTargeting(AbstractEntity mob,
                                             Supplier<? extends EntityLiving> towerSupplier) {
        mob.targetSelector.clear();
        mob.targetSelector.a(1, new AlienTargetGoal(mob, towerSupplier));
    }
```

- [ ] **Step 5: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Verify the vanilla install methods are untouched**

Run: `git diff event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/HostileGoals.java`

Expected: the diff shows **only** added lines (new method + imports). Any removed or modified line
inside `install` or `installRanged` means galactic-boss is at risk — revert and re-apply.

- [ ] **Step 7: Commit**

```bash
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/hook/AlienDamageListener.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/AlienTargetGoal.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AbstractEntity.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/goal/HostileGoals.java
git commit -m "feat(event-plugin): add the tower-aware alien target goal"
```

---

### Task 4: `AlienSpawnService` — mob selection, spawning, and points per kill

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/AlienMobType.java`
- Modify: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/config/EntityDefinition.java` (add `followRange`)
- Modify: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/config/RespawnableEntityDefinition.java` (add `mob`)
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AlienSpawnService.java`
- Test: `event-plugin/src/test/java/dev/matswuuu/simulator/alien/game/entity/AlienSpawnServiceTest.java`

**Interfaces:**
- Consumes: `EntityConfig`, `RespawnableEntityDefinition`, `AlienMobProfile` (existing); `HostileGoals.installTowerTargeting` (Task 3); `StarExpeditionConfig` (Task 1).
- Produces:
  - `AlienMobType` enum with `AbstractEntity create(net.minecraft.server.v1_12_R1.World world)`.
  - `static AlienMobProfile toProfile(RespawnableEntityDefinition definition)`
  - `AlienSpawnService(EventWorldService, ConfigSupplier<EntityConfig>, ConfigSupplier<StarExpeditionConfig>, StarExpeditionArena, Supplier<? extends net.minecraft.server.v1_12_R1.EntityLiving> towerSupplier)` — the supplier yields the **NMS** handle, because `AlienTargetGoal` targets an NMS `EntityLiving`. `TowerEntity` holds a *Bukkit* `LivingEntity`, so the unwrap happens at the wiring site in Task 7 via `TowerService.getTowerNmsEntity()`.
  - `void tick()`
  - `void despawnAll()`
  - `boolean isSpawnedAlien(UUID id)`

- [ ] **Step 1: Write the failing test**

Create `event-plugin/src/test/java/dev/matswuuu/simulator/alien/game/entity/AlienSpawnServiceTest.java`:

```java
package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.alien.game.entity.config.RespawnableEntityDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AlienSpawnServiceTest {

    private static RespawnableEntityDefinition definition(String displayName, double maxHealth,
                                                          double damage, double movementSpeed,
                                                          double knockbackResistance) {
        RespawnableEntityDefinition definition = new RespawnableEntityDefinition();
        definition.setName(displayName);
        definition.setDisplayName(displayName);
        definition.setMaxHealth((int) maxHealth);
        definition.setDamage((int) damage);
        definition.setMovementSpeed(movementSpeed);
        definition.setKnockbackResistance(knockbackResistance);
        return definition;
    }

    @Test
    @DisplayName("every configured stat reaches the mob profile")
    void mapsEveryStat() {
        AlienMobProfile profile = AlienSpawnService.toProfile(
                definition("Космический разведчик", 140, 11, 0.4D, 0.35D));

        assertEquals("Космический разведчик", profile.getDisplayName());
        assertEquals(140.0D, profile.getMaxHealth());
        assertEquals(11.0D, profile.getDamage());
        assertEquals(0.4D, profile.getMovementSpeed());
        assertEquals(0.35D, profile.getKnockbackResistance());
    }

    @Test
    @DisplayName("follow range falls back to the profile default when unset")
    void followRangeDefaults() {
        RespawnableEntityDefinition definition = definition("Хранитель артефакта", 420, 20, 0.25D, 0.9D);
        assertEquals(32.0D, AlienSpawnService.toProfile(definition).getFollowRange());
    }

    @Test
    @DisplayName("a configured follow range is honoured")
    void followRangeIsConfigurable() {
        RespawnableEntityDefinition definition = definition("Фазовый охотник", 240, 16, 0.32D, 0.55D);
        definition.setFollowRange(48.0D);
        assertEquals(48.0D, AlienSpawnService.toProfile(definition).getFollowRange());
    }

    @Test
    @DisplayName("a definition without a model display still produces a usable profile")
    void modelDisplayIsOptional() {
        AlienMobProfile profile = AlienSpawnService.toProfile(
                definition("Космический разведчик", 140, 11, 0.4D, 0.35D));
        assertNull(profile.getModelDisplay());
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :event-plugin:test --tests '*AlienSpawnServiceTest' --console=plain`

Expected: compilation failure — `cannot find symbol: method toProfile`.

- [ ] **Step 3: Add the two config fields**

In `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/config/EntityDefinition.java`,
add this field after `knockbackResistance`:

```java
    /**
     * How far the mob notices its target, in blocks. Defaults to the same 32 blocks as
     * {@link AlienMobProfile#defaults()}, which is also the vanilla zombie value.
     */
    private double followRange = 32.0;
```

and add the import `dev.matswuuu.simulator.alien.game.entity.AlienMobProfile`.

In `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/config/RespawnableEntityDefinition.java`,
add the import `dev.matswuuu.simulator.alien.game.entity.mobs.AlienMobType` and this field:

```java
    /**
     * Which NMS mob class this definition spawns. The {@code type} inherited from
     * {@link EntityDefinition} stays required for the other events but is unused here, because the
     * mob is constructed directly rather than spawned as a vanilla entity.
     */
    @NotNull
    private AlienMobType mob = AlienMobType.BRUISER;
```

- [ ] **Step 4: Create `AlienMobType`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/AlienMobType.java`:

```java
package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.World;

/**
 * Selects which NMS mob class a config definition spawns.
 *
 * <p>The names are bound from YAML by Jackson's default enum naming, so they are upper case.
 */
public enum AlienMobType {

    /**
     * Plain melee bruiser. The default, and the safest pick for an event whose mobs exist to walk
     * at a tower.
     */
    BRUISER(AlienBruiser::new),

    /**
     * Ranged acid spitter; its splash potion applies slowness to whatever it hits, including the
     * players defending the tower.
     */
    SPITTER(AcidSpitter::new),

    /**
     * Ranged fireball thrower.
     */
    IFRIT(AlienIfrit::new),

    /**
     * Melee bruiser that ignites the ground under its target. Note this damages the tower's
     * surroundings, not the tower itself.
     */
    BRUTE(MagmaBrute::new),

    /**
     * Egg thief. Carries nothing unless a {@code StealableProvider} is supplied, and star-expedition
     * supplies none — so a thief spawned here idles instead of attacking. Pick {@link #BRUISER} or
     * {@link #SPITTER} for this event.
     */
    THIEF(EggThief::new);

    private final java.util.function.Function<World, AbstractEntity> factory;

    AlienMobType(java.util.function.Function<World, AbstractEntity> factory) {
        this.factory = factory;
    }

    /**
     * @param world the world to construct the mob in
     * @return a freshly constructed mob. Its goals are already installed by the
     * {@link AbstractEntity} constructor.
     */
    public AbstractEntity create(World world) {
        return factory.apply(world);
    }
}
```

- [ ] **Step 5: Create `AlienSpawnService`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AlienSpawnService.java`:

```java
package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.game.entity.config.RespawnableEntityDefinition;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import dev.matswuuu.simulator.alien.game.entity.hook.AlienDeathListener;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionArena;
import dev.matswuuu.simulator.alien.starexpedition.config.StarExpeditionConfig;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayer;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import net.minecraft.server.v1_12_R1.DamageSource;
import net.minecraft.server.v1_12_R1.EntityHuman;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Spawns the event's alien mobs from config and pays the players for killing them.
 *
 * <p>Distinct from the older {@code EntityService}, which spawns vanilla mobs and is currently
 * dead code. This one constructs the NMS mobs directly and steers them at the tower.
 *
 * <p>Mobs are never persisted: an unregistered {@code EntityZombie} subclass has no save id, so a
 * chunk save writes nothing. A chunk unload mid-round therefore loses the spawn bookkeeping. That
 * is accepted for a single arena round and recorded in the design spec as a known risk.
 */
public class AlienSpawnService {

    private static final Logger LOGGER = Logger.getLogger(AlienSpawnService.class.getName());

    private static final long RESPAWN_CHECK_INTERVAL_TICKS = 20L;

    private final EventWorldService worldService;
    private final ConfigSupplier<EntityConfig> entityConfig;
    private final ConfigSupplier<StarExpeditionConfig> rewardConfig;
    private final StarExpeditionArena arena;
    private final Supplier<? extends LivingEntity> towerSupplier;

    private final List<SpawnedAlien> spawned = new ArrayList<>();
    private boolean initialised;

    public AlienSpawnService(EventWorldService worldService,
                             ConfigSupplier<EntityConfig> entityConfig,
                             ConfigSupplier<StarExpeditionConfig> rewardConfig,
                             StarExpeditionArena arena,
                             Supplier<? extends LivingEntity> towerSupplier) {
        this.worldService = worldService;
        this.entityConfig = entityConfig;
        this.rewardConfig = rewardConfig;
        this.arena = arena;
        this.towerSupplier = towerSupplier;
    }

    /**
     * Translates a config definition into the tuning object the mob applies to itself.
     *
     * <p>Pure, and therefore unit tested: this is the seam where a YAML typo becomes a mob with
     * the wrong speed, and it is much cheaper to catch here than on a live server.
     *
     * @param definition the configured mob
     * @return the profile to apply
     */
    public static AlienMobProfile toProfile(RespawnableEntityDefinition definition) {
        return AlienMobProfile.builder()
                .displayName(definition.getDisplayName())
                .modelDisplay(definition.getModelDisplay())
                .maxHealth(definition.getMaxHealth())
                .damage(definition.getDamage())
                .movementSpeed(definition.getMovementSpeed())
                .followRange(definition.getFollowRange())
                .knockbackResistance(definition.getKnockbackResistance())
                .build();
    }

    /**
     * Spawns everything once, then keeps dead aliens respawning on their configured interval.
     */
    public void tick() {
        if (!initialised) {
            initialise();
            return;
        }
        tickRespawns();
    }

    private void initialise() {
        initialised = true;
        for (RespawnableEntityDefinition definition : entityConfig.get().getEntities()) {
            for (Location location : spawnLocations(definition)) {
                if (spawn(definition, location) != null) {
                    // One alien per configured spawn point, capped by the definition's probability
                    // inside spawn(...).
                }
            }
        }
    }

    private List<Location> spawnLocations(RespawnableEntityDefinition definition) {
        List<Location> locations = new ArrayList<>();
        for (EventWorld eventWorld : worldService.getWorlds()) {
            eventWorld.getMap().getPoints(definition.getSpawnPoint())
                    .forEach(point -> locations.add(point.getAdjustedLocation()));
        }
        return locations;
    }

    private AbstractEntity spawn(RespawnableEntityDefinition definition, Location location) {
        AbstractEntity alien = definition.getMob().create(
                (net.minecraft.server.v1_12_R1.World) location.getWorld().getHandle());
        if (alien == null) {
            return null;
        }
        if (java.util.concurrent.ThreadLocalRandom.current().nextDouble() >= definition.getProbability()) {
            // Rolled out of this spawn attempt; do not leave a live mob behind.
            alien.die(DamageSource.FIRE);
            return null;
        }

        alien.applyProfile(toProfile(definition));
        if (!alien.targetSelector.b.isEmpty()) {
            // Only mobs that actually hunt should be redirected at the tower. EggThief installs no
            // target goals, and pointing it at the tower would turn a thief into an attacker.
            HostileGoals.installTowerTargeting(alien, towerSupplier::get);
        } else {
            LOGGER.warning("Mob type " + definition.getMob() + " installs no target goals; "
                    + "leaving " + definition.getId() + " unsteered.");
        }
        alien.setDeathListener(this::onAlienDeath);

        spawned.add(new SpawnedAlien(definition, location, alien));
        return alien;
    }

    private void tickRespawns() {
        long now = System.currentTimeMillis();
        for (SpawnedAlien entry : spawned) {
            if (entry.alien.isAlive()) {
                continue;
            }
            long interval = entry.definition.getRespawnInterval().toMillis();
            if (interval < 0 || now < entry.nextSpawnTime) {
                continue;
            }
            entry.alien = spawn(entry.definition, entry.location);
            entry.nextSpawnTime = now + interval;
        }
    }

    private void onAlienDeath(AbstractEntity alien, EntityHuman killer) {
        if (killer == null) {
            return;
        }
        try {
            awardKill(killer);
        } catch (RuntimeException e) {
            // AbstractEntity.die() runs before super.die(); letting this escape would abort the
            // death and leave an undeletable mob spamming the log every tick.
            LOGGER.log(Level.SEVERE, "Failed to award a star-expedition kill", e);
        }
    }

    private void awardKill(EntityHuman killer) {
        if (!(killer.getBukkitEntity() instanceof Player player)) {
            return;
        }
        StarExpeditionPlayer eventPlayer = player.<StarExpeditionPlayer>getBungeePlayer();
        if (eventPlayer == null) {
            return;
        }
        int points = rewardConfig.get().getPointsPerAlien();
        eventPlayer.setPoints(eventPlayer.getPoints() + points);
        eventPlayer.addStatistic(AlienStatisticsKey.KILLED_ALIENS, 1);
    }

    /**
     * @param id an entity UUID
     * @return whether this service spawned that entity, and therefore whether its death is ours
     */
    public boolean isSpawnedAlien(UUID id) {
        return spawned.stream().anyMatch(entry -> entry.alien.getUniqueId().equals(id));
    }

    /**
     * Removes every living alien. Called when the tower falls so nothing loiters during the results
     * screen.
     */
    public void despawnAll() {
        for (SpawnedAlien entry : spawned) {
            if (entry.alien.isAlive()) {
                entry.alien.remove();
            }
        }
        spawned.clear();
    }

    private static final class SpawnedAlien {

        private final RespawnableEntityDefinition definition;
        private final Location location;
        private AbstractEntity alien;
        private long nextSpawnTime;

        private SpawnedAlien(RespawnableEntityDefinition definition, Location location,
                             AbstractEntity alien) {
            this.definition = definition;
            this.location = location;
            this.alien = alien;
        }
    }
}
```

- [ ] **Step 6: Run the tests to verify they pass**

Run: `./gradlew :event-plugin:test --console=plain`

Expected: `BUILD SUCCESSFUL`, `TowerRewardsTest` and `AlienSpawnServiceTest` both pass.

- [ ] **Step 7: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 8: Commit**

```bash
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/mobs/AlienMobType.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/config/EntityDefinition.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/config/RespawnableEntityDefinition.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/game/entity/AlienSpawnService.java \
  event-plugin/src/test/java/dev/matswuuu/simulator/alien/game/entity/AlienSpawnServiceTest.java
git commit -m "feat(star-expedition): spawn the configured alien mobs and pay for kills"
```

---

### Task 5: `TowerService` — lifecycle, health label, penalty and defeat

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerService.java`

**Interfaces:**
- Consumes: `TowerEntity` (Task 2), `TowerConfig` (Task 1), `TowerRewards` (Task 1), `AlienSpawnService` (Task 4).
- Produces:
  - `TowerService(StarExpeditionArena arena, EventWorldService worldService, EventLifecycleService lifecycleService, ConfigSupplier<TowerConfig> config, AlienSpawnService alienSpawnService)`
  - `void tick()`
  - `void onTowerDeath()`
  - `boolean isTower(UUID id)`
  - `LivingEntity getTowerEntity()` — the Bukkit handle, `null` until spawned
  - `net.minecraft.server.v1_12_R1.EntityLiving getTowerNmsEntity()` — `null` until spawned; **this** is what feeds the alien target supplier
  - `void shutdown()`

No unit test is possible — this drives Wada managers and the arena context.

- [ ] **Step 1: Create `TowerService`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerService.java`.
The Wada call shapes below are copied from `HydraService`, which is the working reference for
`WorldText` labels and toast messages:

```java
package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionArena;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayer;
import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.event.GameState;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleService;
import dev.matswuuu.simulator.event.world.EventWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.ToastMessage;
import gg.cristalix.wada.component.worldtext.data.WorldText;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Owns the tower's arrival, its health readout, and the round-ending consequences of its fall.
 *
 * <p>There is exactly one tower per arena instance, so this holds at most one {@link TowerEntity}
 * and no collection of them.
 */
public class TowerService {

    /**
     * Ticks between the tower falling and the arena ending. Matches
     * {@code HydraService#END_DELAY_TICKS}: long enough for the players to watch the leaderboard
     * drop, short enough not to drag the round out.
     */
    private static final long END_DELAY_TICKS = 100L;

    /**
     * Distinct key so the tower's label is never confused with the hydra's if both arenas are ever
     * loaded in one server.
     */
    private static final String HEALTH_LABEL_KEY = "star-expedition-tower";

    private final StarExpeditionArena arena;
    private final EventWorldService worldService;
    private final EventLifecycleService lifecycleService;
    private final ConfigSupplier<TowerConfig> config;
    private final AlienSpawnServiceRef alienSpawnService;

    private TowerEntity tower;
    private WorldText healthLabel;
    private long currentTick;
    private long invulnerableEndTick;
    private long spawnEndTick;
    private boolean spawnComplete;
    private boolean fallen;

    /**
     * Narrow callback so this class does not need the whole spawn service.
     */
    @FunctionalInterface
    public interface AlienSpawnServiceRef {
        void despawnAll();
    }

    public TowerService(StarExpeditionArena arena,
                        EventWorldService worldService,
                        EventLifecycleService lifecycleService,
                        ConfigSupplier<TowerConfig> config,
                        AlienSpawnServiceRef alienSpawnService) {
        this.arena = arena;
        this.worldService = worldService;
        this.lifecycleService = lifecycleService;
        this.config = config;
        this.alienSpawnService = alienSpawnService;
    }

    /**
     * @return the tower as a plain living entity, or {@code null} before it has spawned. This is
     * what the alien target goal is pointed at.
     */
    public LivingEntity getTowerEntity() {
        return tower == null ? null : tower.getEntity();
    }

    /**
     * @param id an entity UUID
     * @return whether that entity is this arena's tower
     */
    public boolean isTower(UUID id) {
        return tower != null && tower.getEntity().getUniqueId().equals(id);
    }

    public void tick() {
        if (fallen || arena.getGameState() != GameState.STARTED) {
            return;
        }
        currentTick++;

        if (tower == null) {
            beginSpawn();
            return;
        }
        if (!tower.isAlive()) {
            onTowerDeath();
            return;
        }
        if (!spawnComplete) {
            updateSpawnSequence();
            return;
        }
        updateHealthLabel();
    }

    private void beginSpawn() {
        TowerConfig config = config.get();
        Location location = worldService.requireLocation(config.getSpawnPoint());
        tower = TowerEntity.spawn(config, location);

        long spawnTicks = config.getSpawnDuration().toMillis() / 50L;
        invulnerableEndTick = currentTick + config.getInvulnerableDuration().toMillis() / 50L;
        spawnEndTick = currentTick + spawnTicks;

        broadcastToast("§dВнимание! §7Оборонная башня высаживается...");
    }

    private void updateSpawnSequence() {
        if (currentTick >= invulnerableEndTick && tower.getEntity().isInvulnerable()) {
            tower.allowDamage();
            broadcastToast("§aБашня больше не неуязвима — пришельцы атакуют!");
        }
        if (currentTick >= spawnEndTick) {
            spawnComplete = true;
            createHealthLabel();
            broadcastToast("§cБашня выставлена. §7Не дайте ей пасть.");
        }
    }

    private void createHealthLabel() {
        healthLabel = WorldText.builder()
                .text(labelText())
                .location(tower.getEntity().getLocation().add(0, 7, 0))
                .scale(1.5)
                .renderDistance(96)
                .lookAtPlayerX(true)
                .shadow(true)
                .showThroughBlocks(true)
                .key(HEALTH_LABEL_KEY)
                .whoCanViewPlayer(arena.getPlayers())
                .build();
        Wada.get().getWorldTextManager().add(healthLabel);
    }

    private String labelText() {
        int percent = (int) Math.round(tower.getHealthFraction() * 100);
        return "§6" + config.get().getDisplayName() + " §7— §f" + percent + "%";
    }

    private void updateHealthLabel() {
        if (healthLabel == null || currentTick % 20L != 0L) {
            return;
        }
        Wada.get().getWorldTextManager().setText(healthLabel, labelText());
    }

    /**
     * Ends the round. Idempotent: both the death listener and the per-tick poll above reach here.
     *
     * <p>The penalty is applied synchronously, well before {@code end()} runs inside the delayed
     * callback, so {@code EventLifecycleService#end()} reads post-haircut scores when it builds the
     * {@code SaveEventRewardPayload}. That is why no change to {@code simulator-core} is needed.
     */
    public void onTowerDeath() {
        if (fallen) {
            return;
        }
        fallen = true;

        Location location = tower != null
                ? tower.getEntity().getLocation()
                : arena.getSpawnLocation();
        playSound(location);

        removeHealthLabel();
        if (tower != null) {
            tower.remove();
        }
        alienSpawnService.despawnAll();

        int percent = applyPointPenalty();
        broadcastToast("§cБашня пала! §7Каждый игрок сохраняет §f" + percent + "% §7своих очков.");

        // Exactly one call, and it must be delayed: end() is not idempotent, so calling it here as
        // well would show two end screens and write the reward payload twice.
        arena.getContext().after(END_DELAY_TICKS, _ -> lifecycleService.end());
    }

    /**
     * @return the percentage of points every player was left with
     */
    private int applyPointPenalty() {
        int percent = config.get().getLostPointsPercent();
        for (StarExpeditionPlayer player : arena.<StarExpeditionPlayer>getEventPlayers()) {
            player.setPoints(TowerRewards.keptPoints(player.getPoints(), percent));
        }
        return percent;
    }

    private void playSound(Location location) {
        for (Player player : arena.getPlayers()) {
            player.playSound(location, Sound.ENTITY_WITHER_DEATH, 3f, 1f);
        }
    }

    public void broadcastToast(String message) {
        ToastMessage toast = ToastMessage.builder().message(message).build();
        for (Player player : arena.getPlayers()) {
            Wada.get().getAlertManager().sendToastMessage(toast, player);
        }
    }

    public void shutdown() {
        removeHealthLabel();
        if (tower != null) {
            tower.remove();
            tower = null;
        }
    }

    private void removeHealthLabel() {
        if (healthLabel != null) {
            Wada.get().getWorldTextManager().remove(healthLabel);
            healthLabel = null;
        }
    }
}
```

Add the explosion particles from `HydraFx.explosion(location, 6, arena.getPlayers())` at the top
of `onTowerDeath()`, mirroring `HydraService.defeat()`, so the round has a visible ending as well as
an audible one. Track the returned `ParticleHandle` and stop it in `shutdown()` if you keep it
running.

- [ ] **Step 2: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`. Resolve the two API-shape items above against `HydraService` until it
does.

- [ ] **Step 3: Sanity-check the penalty runs before the end**

Confirm by reading the final method that `applyPointPenalty()` executes on the same statement
sequence as the FX, and that `lifecycleService.end()` appears exactly once in the whole file.

Run: `grep -n "lifecycleService.end()" event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerService.java`

Expected: exactly one match, inside the `after(...)` lambda.

- [ ] **Step 4: Commit**

```bash
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerService.java
git commit -m "feat(star-expedition): add the tower service and its loss penalty"
```

---

### Task 6: `TowerEventListener` — damage gating and split suppression

**Files:**
- Create: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerEventListener.java`

**Interfaces:**
- Consumes: `TowerService` (Task 5), `AbstractEntity` (existing).
- Produces: `TowerEventListener(TowerService towerService)`.

- [ ] **Step 1: Create `TowerEventListener`**

Create `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerEventListener.java`:

```java
package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SlimeSplitEvent;

import java.util.UUID;

/**
 * Decides what may hurt the tower, and notices when it dies.
 *
 * <p>The damage rule is a single allow-list: only a mob's melee attack lands. That simultaneously
 * stops players (melee and any weapon), suffocation, fall damage, fire, lava and void, so the
 * objective cannot be cheeseable by anything other than doing the actual job.
 */
public class TowerEventListener implements Listener {

    private final TowerService towerService;

    public TowerEventListener(TowerService towerService) {
        this.towerService = towerService;
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!towerService.isTower(event.getEntity().getUniqueId())) {
            return;
        }
        if (!isAlienMelee(event)) {
            event.setCancelled(true);
        }
    }

    /**
     * {@code ENTITY_ATTACK} carries the attacker, so the damager can be checked rather than trusted.
     */
    private boolean isAlienMelee(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !(event instanceof EntityDamageByEntityEvent byEntity)) {
            return false;
        }
        Entity damager = byEntity.getDamager();
        return isAlien(damager);
    }

    /**
     * The damager is the mob's Bukkit handle; the NMS mob behind it is an
     * {@link AbstractEntity}. Comparing the handle rather than the class keeps this working without
     * importing NMS into the listener's logic.
     */
    private boolean isAlien(Entity damager) {
        if (!(damager instanceof org.bukkit.entity.LivingEntity living)) {
            return false;
        }
        return living.getHandle() instanceof AbstractEntity;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        if (!towerService.isTower(id)) {
            return;
        }
        // A magma cube that dies normally bursts into 2-4 smaller cubes. A tower doing that on its
        // way down is both ugly and confusing, and the children would inherit nothing useful.
        event.getDrops().clear();
        event.setDroppedExp(0);
        towerService.onTowerDeath();
    }

    /**
     * Belt and braces for {@link EntityDeathEvent}: cancel the split at the only supported hook,
     * since {@code EntitySlime.die()} spawns the children before the death event is dispatched.
     */
    @EventHandler
    public void onSlimeSplit(SlimeSplitEvent event) {
        if (towerService.isTower(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
```

- [ ] **Step 2: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Commit**

```bash
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/tower/TowerEventListener.java
git commit -m "feat(star-expedition): gate tower damage and stop it splitting on death"
```

---

### Task 7: Wire the arena module

**Files:**
- Modify: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/StarExpeditionConfigModule.java`
- Modify: `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/StarExpeditionModule.java`

**Interfaces:**
- Consumes: `StarExpeditionConfig`, `TowerConfig`, `EntityConfig`, `AlienSpawnService`, `TowerService`, `TowerEventListener`.
- Produces: the wired arena. No new public API.

- [ ] **Step 1: Register the configs**

Replace `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/StarExpeditionConfigModule.java`
with:

```java
package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.starexpedition.config.StarExpeditionConfig;
import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import lombok.Getter;

@Getter
public class StarExpeditionConfigModule extends ArenaConfigModule {

    private ConfigSupplier<StarExpeditionConfig> starExpeditionConfig;
    private ConfigSupplier<EntityConfig> entityConfig;
    private ConfigSupplier<TowerConfig> towerConfig;

    @Override
    public String getPath() {
        return "starExpedition";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.starExpeditionConfig = service.registerConfig(
                StarExpeditionConfig.class, "simulator.event.starExpedition");
        this.entityConfig = service.registerConfig(
                EntityConfig.class, "simulator.event.starExpedition.entity");
        this.towerConfig = service.registerConfig(
                TowerConfig.class, "simulator.event.starExpedition.tower");
    }

}
```

The `entity` registration is new: the file `alien/event/starExpedition/entity.yml` has existed on
disk all along with nothing reading it.

- [ ] **Step 2: Wire the module**

Replace `event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/StarExpeditionModule.java`
with:

```java
package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.simulator.alien.game.entity.AlienSpawnService;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayerInitializer;
import dev.matswuuu.simulator.alien.starexpedition.tower.TowerEventListener;
import dev.matswuuu.simulator.alien.starexpedition.tower.TowerService;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import ru.cristalix.core.event.EventContext;
import tools.jackson.databind.ObjectMapper;

public class StarExpeditionModule extends ArenaModule<StarExpeditionConfigModule, StarExpeditionArena> {

    private AlienSpawnService alienSpawnService;
    private TowerService towerService;

    public StarExpeditionModule(StarExpeditionArena arena,
                                ObjectMapper objectMapper,
                                StarExpeditionConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new StarExpeditionPlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

    @Override
    public void preInit() {
        super.preInit();
        this.towerService = new TowerService(
                arena,
                worldService,
                lifecycleService,
                configModule.getTowerConfig(),
                () -> {
                    if (alienSpawnService != null) {
                        alienSpawnService.despawnAll();
                    }
                });
        this.alienSpawnService = new AlienSpawnService(
                worldService,
                configModule.getEntityConfig(),
                configModule.getStarExpeditionConfig(),
                arena,
                // NMS, not Bukkit: AlienTargetGoal targets net.minecraft EntityLiving.
                towerService::getTowerNmsEntity);
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new TowerEventListener(towerService));
        context.every(1L, _ -> {
            towerService.tick();
            alienSpawnService.tick();
        });
    }

    @Override
    public void destroy() {
        super.destroy();
        if (alienSpawnService != null) {
            alienSpawnService.despawnAll();
        }
        if (towerService != null) {
            towerService.shutdown();
        }
    }

}
```

The tower must exist before the first alien so the aliens have something to walk at, so
`towerService.tick()` is deliberately ordered before `alienSpawnService.tick()`.

- [ ] **Step 3: Compile**

Run: `./gradlew :event-plugin:compileJava --console=plain`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Confirm galactic-boss is untouched**

Run: `git diff --stat -- event-plugin/src/main/java/dev/matswuuu/simulator/alien/galacticboss/`

Expected: empty output.

- [ ] **Step 5: Run the whole build**

Run: `./gradlew build --console=plain`

Expected: `BUILD SUCCESSFUL`. This also runs the two test classes.

- [ ] **Step 6: Commit**

```bash
git add event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/StarExpeditionConfigModule.java \
  event-plugin/src/main/java/dev/matswuuu/simulator/alien/starexpedition/StarExpeditionModule.java
git commit -m "feat(star-expedition): wire the tower defense event"
```

---

### Task 8: Config repo YAML and end-to-end verification

**Files:**
- Modify: `configs/alien/event/starExpedition/entity.yml`
- Create: `configs/alien/event/starExpedition/tower.yml`
- Create: `configs/alien/event/starExpedition.yml`

**Interfaces:**
- Consumes: every task above.
- Produces: a running event. No code.

- [ ] **Step 1: Add `mob:` to the three alien definitions**

In `configs/alien/event/starExpedition/entity.yml`, add a `mob:` line to each of the three entries,
directly after its `type:` line.

For `space-scout` (140 HP, damage 11, speed 0.4, the numerous chaff mob):

```yaml
            mob: BRUISER
```

For `phase-hunter` (240 HP, damage 16, knockback 0.55, a rarer bruiser):

```yaml
            mob: BRUISER
```

For `artifact-guardian` (420 HP, damage 20, speed 0.25, knockback 0.9, the heavy):

```yaml
            mob: BRUTE
```

Leave the `type: ZOMBIE` lines in place — `EntityDefinition.type` is still `@NotNull` and is still
read by the other three events. Leave the `abilities:` blocks untouched; nothing reads them, in
this event or any other.

- [ ] **Step 2: Create `tower.yml`**

Create `configs/alien/event/starExpedition/tower.yml`:

```yaml
simulator:
  event:
    starExpedition:
      tower:
        displayName: "Оборонная башня"
        spawnPoint: tower
        entityType: MAGMA_CUBE
        hitboxSize: 4
        maxHealth: 3000.0
        spawnDuration: PT10S
        invulnerableDuration: PT8S
        lostPointsPercent: 50
        modelDisplay:
          path: bedrock/event/tower.model
          texturePath: texture1
          scale: 1.0
          baseSize: 4.0
          pos:
            - 0.0
            - 0.0
            - 0.0
          rotation:
            - 0.0
            - 0.0
            - 0.0
```

`maxHealth: 3000.0` is tuned against the authored mob damage in `entity.yml`: three definition
tiers at 11/16/20 damage apiece, respawning every 20–40 seconds, means the tower has to survive
far more hits than a single player can land in the round. Lower it once the tower's real
time-to-kill is observed.

- [ ] **Step 3: Create the scoring config**

Create `configs/alien/event/starExpedition.yml`:

```yaml
simulator:
  event:
    starExpedition:
      pointsPerAlien: 1
```

- [ ] **Step 4: Confirm the config repo is a separate repository**

Run: `git -C /home/matswuuu/IdeaProjects/cristalix/simulators/configs rev-parse --show-toplevel`

If it resolves to the `configs` directory, commit there separately:

```bash
git add alien/event/starExpedition/entity.yml alien/event/starExpedition/tower.yml alien/event/starExpedition.yml
git commit -m "feat(star-expedition): configure the tower defense aliens and the tower"
```

- [ ] **Step 5: Verify the map has the required world points**

In the map editor for map `e4`, confirm these points exist. `worldService.requireLocation` throws on
a missing point, so a missing `tower` point is a first-tick crash rather than a config warning:

- `tower` — where the tower spawns.
- `r-entity` — where aliens spawn; referenced by all three alien definitions.

- [ ] **Step 6: Verify the Bedrock model exists**

Confirm `bedrock/event/tower.model` resolves in the `simulators/assets` repository. If it does not,
pick an existing model and update `path` in `tower.yml`. A missing model yields a vanilla
magma-cube-sized cube instead of a tower, which looks like a config bug but is an asset bug.

- [ ] **Step 7: Runtime checklist**

Start the event server and run one full round. Check each of these, because every one of them is a
silent failure mode rather than an exception:

1. The tower spawns at the `tower` point with the configured model, and does **not** take damage for
   the first 8 seconds.
2. `maxHealth` is the configured 3000, **not** `hitboxSize²` (16). If the health bar is a sliver,
   `setSize` ran after the attribute write — see `TowerEntity.spawn`.
3. Aliens path toward the tower and damage it. If they ignore it and walk at players instead, the
   target swap in `AlienSpawnService.spawn` did not run, or `EggThief`-style empty target selectors
   skipped it — check the warning log.
4. A player who hits an alien is chased by that alien for ~5 seconds, after which it returns to the
   tower.
5. Players cannot damage the tower, and neither can fire, fall or lava.
6. When the tower dies it does **not** burst into small cubes.
7. The Wada leaderboard drops to the haircut value within a second, and every player sees the
   toast naming the percentage.
8. The `EndScreen` appears and the `event-points` reward matches the post-haircut scores.
9. On arena teardown, no alien or the tower is left in the world.

- [ ] **Step 8: Final build and full test run**

Run: `./gradlew build --console=plain`

Expected: `BUILD SUCCESSFUL`, both test classes green.