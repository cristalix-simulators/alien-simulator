# Star Expedition — Tower Defense Design

**Date:** 2026-10-03
**Status:** Design approved, awaiting implementation plan
**Scope:** `event-plugin` module + `configs` repository

## Goal

Turn `star-expedition` from a wired-but-empty skeleton into a tower-defense event:

- A single **tower** stands in the arena with configurable HP.
- **Aliens attack the tower**; players must protect it by killing them.
- When the tower falls, every player keeps only **N%** of their points, N being a
  config value, and the event ends immediately.

## Starting state

The event is a skeleton. `StarExpeditionModule` registers no services, no listeners
and no tickers. Concretely:

- No `StarExpeditionConfig` exists; the arena inherits only the four
  `ArenaConfigModule` configs.
- `StarExpeditionConfigModule.registerConfigs` is a bare `super` call, so
  `entity.yml` is **orphaned** — nothing registers `EntityConfig` for this event.
- **Nothing spawns aliens anywhere.** `EntityService.spawnAll()` has zero call
  sites repo-wide, and `EntityService.spawnEntity` spawns *vanilla* mobs from
  `definition.getType()`, never the five NMS mobs in `game/entity/mobs/`. The NMS
  mobs (`AcidSpitter`, `AlienIfrit`, `MagmaBrute`, `AlienBruiser`, `EggThief`)
  are never constructed anywhere in the repository.
- `StarExpeditionPlayer` registers the `KILLED_ALIENS` statistic but no code
  increments it, and no code awards points. `EventPlayer.points` would be `0` for
  every player.
- `AlienDeathListener` exists with zero implementors.

So this feature necessarily also builds the alien spawner and the points loop.
Both are prerequisites of the stated goal, not scope creep.

## Decisions

| # | Question | Decision | Rationale |
|---|---|---|---|
| 1 | Tower count | **One per instance** | Makes the points penalty unambiguous: one global loss event, one flat N% for everyone. |
| 2 | Targeting priority | **Tower beats players** | Kingdom Rush model: aliens march on the objective; players peel aggro by dealing damage, not by body-blocking. Forces a single custom target goal — see [Targeting](#targeting). |
| 3 | Points source | **Per kill, during play** | Matches the product spec ("top by number of aliens") and gives the penalty a live balance to cut. |
| 4 | Penalty timing | **One-shot haircut at the moment of the fall** | Literal reading of "receive only N% of their points"; visible on the HUD leaderboard within one tick. |
| 5 | Lose condition | **Immediate defeat** | The haircut *is* the result. Mirrors `HydraService.defeat()`. Avoids "why is the game still running after we lost". |
| 6 | Alien implementation | **Reuse the five existing NMS mobs** | `entity.yml` is already authored; only a mob-class selector is new. No new alien AI. |
| 7 | Player interaction | **None** | The tower is a pure HP bar. Repair is a follow-up that slots onto `TowerService` without changing anything above it. |

### Rejected alternatives

- **Nearest-of-both targeting (Q2).** Thrashes: a mob walking at the tower gets
  yanked onto a player standing behind it, then back.
- **Role split — designated raiders (Q2).** Needs a per-mob role flag and doubles
  the tuning surface.
- **Persistent post-fall multiplier (Q4).** Not literally "N% of their points" —
  a player already on 10,000 would keep all of it. Also invites post-fall farming.
- **Penalty at end of event only (Q4).** Needs a hook into `EventLifecycleService`,
  which lives in `simulator-core`, not this repo. Defers the drama to the results
  screen.
- **New NMS mobs matching the three `abilities:` blocks in YAML (Q6).** Honours the
  config but requires three new `AlienGoal` implementations. Deferred: the
  `abilities:` blocks are unread in **all four** events today, so leaving them
  unread is consistent with the codebase rather than a shortcut.

## Architecture

New package `starexpedition/tower/`, plus additive changes to `game/entity/`.

### New — `starexpedition/tower/`

- **`TowerConfig`** — the config from the request, including `maxHealth`.
- **`EntityTower`** — thin wrapper over a Bukkit `LivingEntity`, modelled on
  `HydraEntity`.
- **`TowerService`** — tower lifecycle, HP label, fall reaction, penalty.
- **`TowerEventListener`** — damage gating, death, and slime-split suppression.

### New — `game/entity/`

- **`AlienTargetGoal extends AlienGoal`** — the single goal that owns targeting for
  tower-defense mobs, replacing the vanilla hurt-by-target and nearest-player pair
  (see [Targeting](#targeting) for why the vanilla pair cannot coexist with a tower
  goal). Resolves the tower through a `Supplier<TowerEntity>`.
- **`HostileGoals.installWithTowerTarget(mob, tower)`** — new overload. The existing
  `install(mob)` and `installRanged(mob)` stay byte-identical so `galactic-boss`
  cannot regress.
- **`AlienMobType`** — `BRUISER | SPITTER | IFRIT | BRUTE | THIEF`, each a
  constructor reference to an NMS mob class.
- **`AlienSpawnService`** — spawns the NMS mobs from `EntityConfig` at `spawnPoint`
  map points, builds each `AlienMobProfile`, handles respawns, and installs the
  `AlienDeathListener` that awards points.

### Modified

- `RespawnableEntityDefinition` — new `AlienMobType mob` field.
- `EntityDefinition` — new `followRange` field (default `32.0`).
- `StarExpeditionConfigModule` — register `TowerConfig`, `StarExpeditionConfig` and
  the currently-orphaned `EntityConfig`.
- `StarExpeditionModule` — build services, subscribe the listener, tick at 20 Hz,
  shut down cleanly.

### Deliberately not done

`EntityTower` duplicates `HydraEntity` rather than extracting a shared
`ArenaObjectiveEntity` base. The two are near-identical and the honest long-term
move is one class, but extracting it puts a shipped event (`galactic-boss`) in the
blast radius of a tower feature for no functional gain. **Worth a follow-up.**

## Tower lifecycle

Spawn is driven from `TowerService.tick()`, polled at 20 Hz (`context.every(1L, ...)`)
and gated on
`GameState.STARTED`. The arena exposes no game-start hook; polling is the
`HydraService` pattern.

1. `worldService.requireLocation(config.getSpawnPoint())`.
2. `TowerEntity.spawn(...)` in this exact order:
   `spawnEntity` → `setSize(hitboxSize)` → `setAI(false)` →
   `setRemoveWhenFarAway(false)` → `setSilent(true)` → `setFallDistance(0)` →
   `setAttribute(GENERIC_MAX_HEALTH, maxHealth)` → `setHealth(maxHealth)` →
   `setInvulnerable(true)` → apply model.
3. Repeat `VOID` / `ELECTRIC` particles over `spawnDuration`, a Wada `Counting`
   countdown, a portal-ambient sound, a toast.
4. At `invulnerableDuration`: `allowDamage()` + toast.
5. At `spawnDuration`: re-apply the model, then create the `WorldText` HP label,
   refreshed at 1 Hz (`currentTick % 20` against the 20 Hz tick) and scoped to
   `arena.getPlayers()`.

The invulnerability window is load-bearing, not decoration: without it the first
aliens to arrive get free damage before players can react.

**Units.** `EventContext.every(long, Consumer)` passes its delay straight through to
`BukkitRunnable.runTaskTimer(Plugin, long, long)`, whose arguments are **ticks** of 50 ms.
So `context.every(1L, ...)` — what `StarExpeditionModule` and `GalacticBossModule` both
use — is **20 Hz**, and `TowerService`'s `currentTick` counts ticks. Duration thresholds
are therefore converted with `Duration.toMillis() / 50`, and the health label is
refreshed on `currentTick % 20` to land at 1 Hz. `after(...)` likewise takes ticks, which
is what makes `END_DELAY_TICKS = 100` five seconds.

### Order is load-bearing: `setSize` clobbers attributes

`EntitySlime.setSize(int, boolean)` (`EntitySlime.java:36`) does:

```java
this.getAttributeInstance(GenericAttributes.maxHealth).setValue(i * i);
this.getAttributeInstance(GenericAttributes.MOVEMENT_SPEED).setValue(0.2F + 0.1F * i);
```

So `setSize` must run **before** the max-health write, or the configured HP is
silently overwritten with `hitboxSize²`.

### Aliens must be suppressed from splitting

`EntitySlime.die()` (`EntitySlime.java:146`) spawns 2–4 children of size `i/2`
whenever `size > 1 && health <= 0`. A size-4 tower would burst into four small
cubes on death. `TowerEventListener` therefore listens for `org.bukkit.event.entity.SlimeSplitEvent`
on the tower and calls `setCancelled(true)` — the supported Bukkit hook, rather
than fighting the NMS internals.

**The same bug very likely exists in `galactic-boss` today**: the Hydra is also a
size-N `MAGMA_CUBE` and nothing cancels its `SlimeSplitEvent` either. Out of scope
here, but worth filing.

## Damage flow

`TowerEventListener`:

- **`EntityDamageEvent` on the tower** → cancel unless the cause is `ENTITY_ATTACK`
  **and** the damager is an `AbstractEntity`. This single rule blocks players (melee
  and any weapon), fall, fire, lava and void at once. Requirement 7 falls out for
  free.
- **`EntityDeathEvent` on the tower** → clear drops, zero XP, then
  `towerService.onTowerDeath()`.
- **`SlimeSplitEvent` on the tower** → cancel.

## Targeting

### Why two competing target goals do not work

The obvious design — add a tower goal at priority 2 and push
`PathfinderGoalNearestAttackableTarget<EntityHuman>` down to 3 — **does not work**.
Verified against the 1.12.2 NMS sources:

1. `PathfinderGoal.a` is the mutex mask, and its setter `a(int)` is an obfuscated
   alias for `setMutexBits`. Both `PathfinderGoalNearestAttackableTarget` (line 33)
   and `PathfinderGoalHurtByTarget` (line 18) call `this.a(1)`, so **both claim
   mutex bit 1**. `javap` prints this call as `a:(I)V`, never as `setMutexBits`, so
   grepping disassembly for the method name finds nothing. An earlier draft of this
   spec claimed mask `0` and was wrong.
2. `PathfinderGoalSelector.a(item, item2)` is `(item.a.h() & item2.a.h()) == 0` — the
   **mutex test**, reached from `b(item)`. This, not the aggregate mask `g`, is what
   excludes a goal. `g` is never written for `targetSelector`. Its three write forms are
   `c(int)` (`g |= bit`), `d(int)` (`g &= ~bit`) and `a(int, boolean)` (delegates to one
   or the other). Exactly two methods call them: the leash branch in
   `EntityCreature.cZ()`, which calls `c(1)` and `d(1)` **directly** at lines 84 and 93,
   and the mount checks in `EntityInsentient.B_()`, which call `a(1|2|4, flag)` — and
   only on every fifth tick. Every one of those calls passes `goalSelector`. So `g` is
   a mount-and-leash suppression mask on `goalSelector`, and permanently `0` on
   `targetSelector`. (That the mount check clears bit 1 again on its next run, undoing
   the leash's own `g |= 1`, is exactly why `g` could never have been a summary of what
   is running.)
3. `PathfinderGoalTarget.b()` — the continuation predicate inherited by
   `NearestAttackableTarget` — ends with
   `this.e.setGoalTarget(entityliving, TargetReason.CLOSEST_ENTITY, true)`.
   `PathfinderGoalSelector` calls `b()` on every running goal **every tick**.

So a player-targeting goal left on the selector would fight the tower goal for
`getGoalTarget()` and, being re-evaluated every tick, would usually win — by tick
order rather than by any designed priority. `PathfinderGoalSelector.clear()` is
also partial: it clears only the registered set `b`, not the running set `c`, so a mob
that has already ticked keeps its old goal running forever with no registered goal
left to reset it. `installTowerTargeting` therefore clears `c` as well, and calls
`setDamageListener` so the goal it creates is actually registered as the damage hook.

### The design that works: one goal owns targeting

`HostileGoals.installWithTowerTarget(mob, tower)` installs **exactly one** goal on
`targetSelector`, replacing both `PathfinderGoalHurtByTarget` and
`PathfinderGoalNearestAttackableTarget<EntityHuman>`. Nothing else on the selector
competes to set the target, so no stomping is possible.

`AlienTargetGoal extends AlienGoal` implements the whole ladder itself, in
priority order. It claims **mutex bit 1** — the same bit both vanilla target
goals claim — so it is mutually exclusive with them by construction, and `clear()`
guarantees exactly one goal as a second line of defence. Claiming no bit at all
would be the most fragile option available.

1. **Retaliate** — if a player damaged this mob recently, target that player.
2. **The tower** — otherwise, if the tower is alive and within `FOLLOW_RANGE`,
   target the tower.
3. **Nearest player** — otherwise, target the nearest player within range.

It re-asserts the target in `updateTask()` each tick, and only when the desired
target differs from `getGoalTarget()`, so it does not thrash. Because it owns the
target's whole lifetime — not extending `PathfinderGoalTarget` means it does not
inherit that class's clearing behaviour — it must also override `onTaskReset()` to
release the target. Without that, a fallen tower remains `getGoalTarget()` for the
rest of the round, and `MagmaBruteFireGoal`, the only consumer that checks for
`null` without also checking `isAlive()`, keeps igniting the tower's ruins.

This preserves the intended feel exactly: players pull aggro by dealing damage
(rule 1), cannot pull aggro by standing near the tower (rule 2 outranks rule 3),
and aliens converge on the tower when no player is engaging them.

`install(AbstractEntity)` and `installRanged(AbstractEntity)` are left untouched, so
`galactic-boss` keeps its current vanilla target set with zero risk.

Melee aliens damage the tower through vanilla `PathfinderGoalMeleeAttack` →
`ATTACK_DAMAGE`; no custom attack code is needed. Ranged aliens (`AcidSpitter`,
`AlienIfrit`, `MagmaBrute`) fire at their goal target, which is now the tower, so
they hit it too.

### The goal must hold a lazy supplier

`AbstractEntity`'s constructor calls `setupGoals()` **before** subclass field
initialisers, and the tower does not exist yet at that point. `AlienTargetGoal`
therefore resolves the tower through a `Supplier<TowerEntity>` read per tick. A
direct field reference would be `null` forever.

This is the trap already documented in `AbstractEntity`'s Javadoc and in
`docs/superpowers/specs/2026-09-29-custom-nms-mobs-design.md`.

### Retaliation window

Rule 1 needs a notion of "recently damaged". `Entity.target` /
`getLastHurtByPlayerTimestamp()` covers player retaliation directly, so prefer that
over inventing a new timer where it suffices. Verify against the 1.12.2
`EntityLiving` source during implementation and record the finding in the
`AlienTargetGoal` Javadoc.

## Points

### Earning

`AlienSpawnService` installs an `AlienDeathListener` on each mob it spawns.
`AbstractEntity.die()` already invokes it before `super.die()` and wraps the
callback in a `RuntimeException` guard, so a throwing host cannot leave an
undeletable mob behind.

```java
onAlienDeath(alien, killer) ->
    killer != null &&
        ((Player) killer.getBukkitEntity()).<StarExpeditionPlayer>getBungeePlayer()
            .also award
```

Award = `setPoints(points + pointsPerAlien)` and
`addStatistic(KILLED_ALIENS, 1)`. The statistic is already registered on
`StarExpeditionPlayer` and reaches the `EndScreen` for free —
`EventLifecycleService.end()` builds its stats map from `getStatistics()`.

`getBungeePlayer()` is a Bukkit extension returning `CustomWorldHolder`; the
type-witness call is the pattern already used in `ZoneIntersectionListener:28`.

### The penalty

On fall, for every `StarExpeditionPlayer` in the arena:

```java
keptPoints(points, lostPointsPercent) = max(0, round(points * lostPointsPercent / 100.0))
```

Extracted as a pure static on `TowerService` specifically so it is unit-testable
without a server. It is the only genuinely pure piece of logic in this feature.

### Defeat sequence

`onTowerDeath()`, idempotent behind a `fallen` flag, called by both the death
listener and the 20 Hz safety-net poll. **The order below is load-bearing** and is
the opposite of the obvious one:

1. `fallen` gate — return if already fallen, otherwise set the flag.
2. Apply the penalty to every player.
3. `after(100, _ -> lifecycleService.end())` — the same 5-second beat
   `HydraService.defeat()` uses.
4. Toast naming the actual percentage, so the loss is explained rather than
   mysterious.
5. Explosion particles at the tower; `ENTITY_WITHER_DEATH` sound.
6. Despawn all remaining aliens — nothing should loiter during the results screen.
7. Remove the HP label.
8. Remove the tower entity.

The score and the end-schedule come **first**, ahead of every cosmetic step,
because `alienSpawnService.despawnAll()` walks the NMS entity list and can throw.
If it ran first and threw, the round would silently never end: no haircut, no end
screen, no reward payload. This ordering is resolved by reordering rather than by
exception handling around a collaborator call.

Because `EventLifecycleService.end()` reads `getPoints()` when it builds
`SaveEventRewardPayload`, and we mutate points 5 seconds earlier, the haircut is
baked into the payload automatically. **No change to `simulator-core` is needed.**
Meanwhile `PlayerService.updateTop()` refreshes the Wada top-2 board at 1 Hz, so
for those 5 seconds players watch the board drop.

### Accepted consequence

The end-screen ranking and the top-3 `WIN` cut-off both read *post-penalty* points,
so a player can finish on the podium having scored less than someone below them.
This is deliberate — the live board and the results must agree, or the last five
seconds look like a bug.

## Configuration

### `TowerConfig` — `simulator.event.starExpedition.tower`

| Field | Type | Default | Validation |
|---|---|---|---|
| `displayName` | `String` | — | `@NotBlank` |
| `spawnPoint` | `String` | `"tower"` | `@NotBlank` |
| `entityType` | `EntityType` | `MAGMA_CUBE` | `@NotNull` |
| `hitboxSize` | `int` | `4` | `@Positive` |
| `maxHealth` | `double` | `1000.0` | `@Positive` |
| `modelDisplay` | `EntityModelDisplay` | — | `@NotNull` |
| `spawnDuration` | `Duration` | — | `@NotNull` |
| `invulnerableDuration` | `Duration` | — | `@NotNull` |
| `lostPointsPercent` | `int` | `50` | `@Min(0) @Max(100)` |

`lostPointsPercent` is an integer percent, not a fraction, so `50` unambiguously
means "keep half" rather than "keep 0.5%". This departs from the `0.0`–`1.0`
fraction convention of `HydraConfig.phase2Threshold`, deliberately: the requirement
was phrased in percent and the field name removes the ambiguity a bare fraction
would create.

No `spawnAnimation` field — unlike `HydraConfig`. The tower's spawn reads as
particles plus a countdown and the model is correct from the start.

### `StarExpeditionConfig` — `simulator.event.starExpedition`

One field: `pointsPerAlien`, default `1`.

This is the one thing added beyond the literal request. Kill reward is event-wide
scoring, not a property of a tower; filing it under `TowerConfig` would be the
kind of thing that confuses the next person tuning the event.

### `RespawnableEntityDefinition` — new field

```java
@NotNull private AlienMobType mob = AlienMobType.BRUISER;
```

`THIEF` is inert without a `StealableProvider` (per its own Javadoc: "star-expedition
is such an event"). Documented, not hidden.

### `EntityDefinition` — new field

```java
private double followRange = 32.0;
```

Matching `AlienMobProfile.defaults()`. Without it the tower goal has no range to
work from; hardcoding it in the mapper would be worse.

### Config-repo changes

- `alien/event/starExpedition/entity.yml` — add `mob:` to the three entries
  (`space-scout`, `phase-hunter`, `artifact-guardian`). The existing `type: ZOMBIE`
  stays: it remains `@NotNull` on the shared `EntityDefinition`, and becomes
  vestigial for this event since the mob class now comes from `mob`.
- `alien/event/starExpedition/tower.yml` — new.
- `alien/event/starExpedition.yml` — new, holds `pointsPerAlien`.

The `abilities:` blocks in `entity.yml` are left untouched. They remain unread,
consistent with all four events.

## File inventory

### New — `event-plugin`

1. `starexpedition/config/StarExpeditionConfig.java`
2. `starexpedition/tower/config/TowerConfig.java`
3. `starexpedition/tower/TowerEntity.java`
4. `starexpedition/tower/TowerService.java`
5. `starexpedition/tower/TowerEventListener.java`
6. `game/entity/AlienSpawnService.java`
7. `game/entity/mobs/AlienMobType.java`
8. `game/entity/goal/AlienTargetGoal.java`
9. `src/test/java/.../starexpedition/tower/TowerServiceTest.java`

### Modified — `event-plugin`

10. `game/entity/config/RespawnableEntityDefinition.java` (+`mob`)
11. `game/entity/config/EntityDefinition.java` (+`followRange`)
12. `game/entity/goal/HostileGoals.java` (+`installWithTowerTarget`)
13. `starexpedition/StarExpeditionConfigModule.java` (+3 registrations)
14. `starexpedition/StarExpeditionModule.java` (wiring)
15. `event-plugin/build.gradle.kts` (+JUnit 5)

### Modified — `configs` repository

16. `alien/event/starExpedition/entity.yml`
17. `alien/event/starExpedition/tower.yml` (new)
18. `alien/event/starExpedition.yml` (new)

## Prerequisites outside code

The build will pass without these and the event will still fail at runtime.

1. **Map `e4` needs a `tower` world point.** `worldService.requireLocation` throws
   when the point is absent, so this is a first-tick crash, not a config warning.
   The `r-entity` spawn points must exist as well.
2. **The tower's Bedrock model must exist in `simulators/assets`.** Unverified —
   the same caveat the existing mob models already carry.

## Testing

`event-plugin` currently has no `src/test` directory and no test dependencies
(`plugin` has JUnit 5.11.4 + Mockito 5.14.2 + DiamondPaper as precedent).

Add JUnit 5 to `event-plugin/build.gradle.kts` and cover `keptPoints`: the `0` and
`100` boundaries, a mid value, rounding behaviour, and that the result is never
negative.

Everything else needs a live server — the NMS mobs, the goal selector and the
Wada managers are not unit-testable, as
`docs/superpowers/specs/2026-09-29-custom-nms-mobs-design.md` already records.

## Risks

1. **`setSize` clobbers `maxHealth`** to `hitboxSize²` if called after the
   attribute write. Mitigated by fixing the order in `TowerEntity.spawn` and by a
   comment at the call site.
2. **Slime splitting** on death, addressed via `SlimeSplitEvent`.
3. **Vanilla target goals cannot be out-prioritised.** `NearestAttackableTarget`
   and `HurtByTarget` both claim mutex bit 1 and re-assert the target every tick,
   so leaving either on `targetSelector` alongside a tower goal
   defeats it silently — no error, the aliens simply never attack the tower.
   `AlienTargetGoal` therefore claims bit 1 as well, so the same test excludes them,
   and `installTowerTargeting` additionally clears the selector outright. If a future
   change adds a target goal to that set, the tower behaviour breaks without any
   visible failure. Record this in the `installWithTowerTarget` Javadoc.
4. **`shouldStart()` doubles as the continuation predicate** — `PathfinderGoal.b()`
   delegates to `a()`. `AlienTargetGoal` must not reset any cooldown in
   `startExecuting()`, or a momentarily-occluded tower stalls the mob permanently.
5. **Mutex bits — corrected after an initially wrong premise.** The first draft of
   this spec claimed both vanilla target goals had mask `0`. They claim **bit 1**,
   via the obfuscated `a(int)` alias. `AlienTargetGoal` therefore claims bit 1 to
   match. It must still **not** claim `FREE_MUTEX_BIT` (8): that bit exists so
   ability goals can run alongside the shared hostile set on `goalSelector`, and a
   target goal has no business sharing a bit with a movement goal. `AlienGoal`'s own
   mutex table omits these two entries and should gain them, or the next reader
   repeats the mistake.
6. **Retaliation window semantics are unverified.** Which 1.12.2 API best expresses
   "recently damaged by a player" must be confirmed against the NMS source during
   implementation. Getting it wrong makes either retaliation permanent (mob ignores
   the tower forever) or absent (players cannot peel aggro at all).
7. **NMS mobs are never persisted.** An unregistered `EntityZombie` subclass has
   no save id, so a chunk save writes nothing. Acceptable inside a single arena
   round, but a `/reload` or chunk unload mid-round loses the spawn state.
8. **Absent config is silent.** `ConfigurationService.bindConfig` substitutes
   `new JsonObject()` for a missing prefix, so a typo'd key (`starExpedition` vs
   `star-expedition`) fails silently and every default applies. Only validation
   violations throw.
9. **`EntityService` stays dead and buggy.** This feature builds a separate
   `AlienSpawnService` rather than fixing `EntityService`'s
   `getName()`-instead-of-`getSpawnPoint()` bug, so that bug survives in the
   meteor-shower and egg-rescue paths. Deliberate: fixing it is a separate change
   with its own regression surface.
10. **The Hydra probably has the slime-split bug too.** Same `MAGMA_CUBE` base, no
    `SlimeSplitEvent` cancellation. Not fixed here; worth filing separately.