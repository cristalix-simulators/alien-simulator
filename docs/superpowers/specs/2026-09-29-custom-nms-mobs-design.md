# Custom NMS Mob System — Design

Date: 2026-09-29
Module: `event-plugin`
Package: `dev.matswuuu.simulator.alien.game.entity`

## Goal

Add a reusable custom-mob system to the event server, built on real NMS mob classes with
per-mob abilities. Usable by any arena; `star-expedition` is the intended first consumer.

Five mobs:

| Class | Russian name | Ability |
|---|---|---|
| `EggThief` | Похититель яиц | Steals a stealable, then flees with a speed boost. Carries a countdown: killed in time → the item is dropped for players; timeout → the item is gone. |
| `AcidSpitter` | Кислотный плевун | Ranged attack that deals damage and applies slowness. |
| `MagmaBrute` | Магмовый громила | Melee that leaves a burning ground area. |
| `AlienBruiser` | Пришелец-вышибала | Melee with golem-scale knockback, and applies exhaustion to the victim. |
| `AlienIfrit` | Инопланетный ифрит | Ranged fireballs. |

## Scope

**In:** the `AbstractEntity` base class, the five mobs, their abilities, host hook
interfaces, `AlienMobProfile` tuning objects.

**Out, deliberately:**

- **Spawning.** No spawn service, no arena wiring, no map-point integration. The existing
  `EntityService` is untouched (note: its `spawnAll()` is never called anywhere, so the
  current entity config is dead code — a separate problem, not ours to fix here).
- **Config wiring.** `AlienMobProfile` is a plain data object with defaults. Wiring it to a
  `ConfigSupplier` is the natural next step, once something spawns mobs.
- **Client mod work.** `event-mod` is not touched. All visuals are Bedrock model swaps.

## Platform facts (verified against the actual jars)

Server: DiamondPaper `1.5.4`, Minecraft 1.12.2, **obfuscated** NMS in
`net.minecraft.server.v1_12_R1`. Bukkit API: `ru.cristalix.core:bukkit-api:1.17.0`.
This is a Paper fork, not stock 1.12.2 — several vanilla names differ.

Three findings that determine the whole design:

1. **`CraftEntity.getEntity` dispatches on `instanceof`, not exact class.**
   Verified: `aload_1; instanceof #259 // EntityZombieHusk; ifeq …`. A subclass of a
   registered NMS entity therefore gets a valid `Craft*` wrapper automatically. No
   `bukkitEntity` hand-assignment, and no `AssertionError`.

2. **`EntityTypes.b` resolves an unregistered subclass to its parent's network id.**
   `EntityTypes.b` is declared `public static final RegistryMaterials<MinecraftKey,
   Class<? extends Entity>>`; the *runtime value* put into it is an `InheritedRegistryMaterials`
   (verified: `new InheritedRegistryMaterials` → `putstatic b`). Its **id → class** direction,
   `InheritedRegistryMaterials.a(Class)`, walks `getSuperclass()` until the superclass lookup
   succeeds, so an **unregistered** subclass resolves to its parent's numeric id. Combined with
   (1), a `EntityZombie` subclass renders as a zombie on the client, and the Bedrock model swap
   then makes it look like an alien.
   The opposite direction has no such fallback — see
   [Known platform constraint: mobs are not persisted](#known-platform-constraint-mobs-are-not-persisted).

3. **`CraftCustomEntity` does not exist**, and the fallback is
   `throw new AssertionError("Unknown entity …")` — reached from the entity tracker each tick,
   from AI retargeting, from every melee swing, and from every fireball spawn. This is why we
   must not invent new NMS entity classes. We only ever *subclass* existing ones.

## Approach

`AbstractEntity extends EntityZombie`. Every mob is a subclass of it.

Rejected alternatives, for the record:

- **Extending `EntityMonster` and registering a new `EntityTypes` id.** Would need a distinct
  server-side entity type, but `PacketPlayOutSpawnEntityLiving` puts
  `EntityTypes.b.a(getClass())` straight on the wire, and the 1.12.2 client has no renderer
  for an unknown id — the mob would be invisible. Registering under a *vanilla* id instead
  collides with the real mob. Fixing it properly means writing obfuscated client NMS in
  `event-mod`, which is out of scope.
- **A server-side NMS mob plus a `FakeEntityAPI` visual mirror.** Works, but keeps two
  representations in sync and `fakeentity` is not on `event-plugin`'s classpath.
- **A different vanilla base per mob** (ifrit on a ghast, bruiser on an iron golem). Since
  `r()` is overridden completely, the inherited behaviour is discarded anyway — so this would
  cost the single common superclass and buy nothing.

## Class structure

```
game/entity/
  AbstractEntity.java          extends EntityZombie
  AlienGoal.java               extends PathfinderGoal
  AlienMobProfile.java         tuning data
  hook/Stealable.java          location + opaque host handle
  hook/StealableProvider.java  host-supplied stealable lookup and outcomes
  hook/AlienDeathListener.java host-supplied death notification
  mobs/EggThief.java
  mobs/AcidSpitter.java
  mobs/MagmaBrute.java
  mobs/AlienBruiser.java
  mobs/AlienIfrit.java
  goal/                        per-mob PathfinderGoal implementations
```

### The super-constructor trap

This is the constraint that shapes the base class. Two virtual methods are invoked *during*
`super(world)`:

- `initAttributes()` from `EntityLiving`'s constructor (bytecode offset 126)
- `r()` — goal registration — from `EntityInsentient`'s constructor (offset 244)

So neither can read subclass state or per-mob tuning. Therefore:

- `r()` is overridden to install **nothing**.
- The `AbstractEntity` constructor body runs after the selectors are built, and does
  `goalSelector.clear(); targetSelector.clear(); setupGoals();`, where `setupGoals()` is the
  per-mob hook.
- `initAttributes()` sets neutral defaults only.
- Tuning is applied after construction via `applyProfile(AlienMobProfile)`.

### `AlienGoal`

`PathfinderGoal` has exactly one abstract method, `a()`, which the goal selector calls
directly. There is **no named `shouldExecute()` in this fork** — the whole `PathfinderGoal` API is
`a()` / `b()` / `g()` / `c()` / `d()` / `e()` plus the three named lifecycle methods. So:

```java
public abstract class AlienGoal extends PathfinderGoal {
    @Override
    public boolean a() {
        return shouldStart();
    }

    public abstract boolean shouldStart();
}
```

`startExecuting()`, `updateTask()` and `onTaskReset()` are inherited under their real names;
`PathfinderGoal.c()`/`d()`/`e()` delegate to them, so overriding the named methods is enough.

**`shouldStart()` does double duty, and this is the single most important thing to know about the
goal API here.** The selector's continuation check runs `a(item)` → `PathfinderGoal.b()`, whose
whole body is `return this.a();`. So the same predicate that decides whether a goal *starts* is
re-evaluated **every tick** for a goal that is *already running*, and a goal that returns `false`
for one tick is reset and restarted. A goal which restarts on a transient failure — a target that
dips behind one block, say — must therefore **not** reset its cooldown in `startExecuting()`,
or a strafing player can hold the mob at zero actions per second indefinitely. The two firing
goals (`AcidSpitGoal`, `FireballGoal`) initialise their countdown in the field for exactly this
reason. See `AlienGoal`'s Javadoc.

Abilities that need navigation or targeting are goals, so the vanilla selector handles
scheduling and preemption. Abilities that are pure state — the thief's countdown, the magma
brute's fire cleanup — are fields driven from `i()`.

### `AbstractEntity` overrides

| Override | Purpose |
|---|---|
| `r()` | no-op; goals are wired in the constructor body |
| `initAttributes()` | neutral defaults |
| `i()` | `super.i()`, then per-tick ability state |
| `die(DamageSource)` | suppress drops/XP, notify `AlienDeathListener` |
| `dropDeathLoot(boolean, int)` | no-op |
| `dropEquipment(boolean, int)` | no-op |
| `isDropExperience()` | `false` |
| `getMonsterType()` | `EnumMonsterType.UNDEFINED` |
| `isDrowning()` / `convertToDrowned()` | suppress the zombie → drowned conversion |
| `p()` | `false` — suppress daylight burning (**not** `dr()`; see below) |
| `F()`, `d(DamageSource)`, `cf()`, `dm()` | silence |

There is deliberately **no** `a(NBTTagCompound)` / `b(NBTTagCompound)` override pair. Persisting a
thief's carry was originally specced here, and the overrides were written — then deleted as dead
code, because the chunk save never reaches them. See
[Known platform constraint: mobs are not persisted](#known-platform-constraint-mobs-are-not-persisted).

### Daylight burning is gated on `p()`, not `dr()`

`dr()` is *not* the daylight predicate. Verified bodies:

```java
// EntityZombie.dr() — just reads a flag
public boolean dr() { return this.bB; }

// EntityZombie.p() — the daylight gate
public boolean p() { return true; }
```

`bB` is the drowned-conversion flag, and its only writer is `p(boolean)`. So overriding `dr()` to
`false` would silently do nothing.

The real daylight check lives in `EntityZombie.n()`, which gates, in order, on `World.D()` (it is
daytime), `!world.isClientSide`, `!isBaby()`, `p()`, `aw()` (the light level at the mob's head
position, and it must be above `0.5f`), a `random.nextFloat() * 30.0f` roll against
`(light - 0.4f) * 2.0f`, and `world.h(new BlockPosition(locX, locY + getHeadHeight(), locZ))` (it
can see the sky). Only then does it fire a Bukkit `EntityCombustEvent` — honouring a cancellation
and the event's duration — and call `setOnFire(int)`.

`p()` has exactly **one** call site, the one inside `n()`, so overriding it to `false` disables
daylight burning surgically, with no other behaviour affected. That is what `AbstractEntity` does.

Note this is also the only reason `getHeadHeight()` returning `float` matters here: `n()` calls it
inside the block-position construction.

Hitbox resizing is **deferred**: `EntityZombie.setSize(float, float)` and `a(float)` are both
`final`. Nothing in the requirements needs a non-humanoid hitbox, and the byte datawatchers
can be written directly if one is needed later.

## Abilities

### `EggThief`

Four phases, driven by state, in a loop.

1. **Hunt.** A goal asks the host `StealableProvider` for the nearest stealable within a
   radius, paths to it, and on arrival calls `provider.onStolen(...)`, enters the carry
   phase, and multiplies `GenericAttributes.MOVEMENT_SPEED`.
2. **Flee.** A flee goal picks a point away from the nearest player and navigates there.
3. **Countdown.** `i()` decrements a timer. On expiry, `provider.onExpired(...)`.
4. **Rest.** The thief rests for 40 ticks and then goes back to hunting, so one thief keeps
   stealing for the whole round instead of standing still after its first countdown. A thief
   that *died* stays in this state permanently — it is already leaving the world.

If the thief dies while carrying, `die()` calls `provider.onDropped(carried, location)`.

The thief is **not** installed with `HostileGoals.install(...)` — it must not acquire a target at
all, and must not stop to punch a player. It installs `PathfinderGoalFloat`, the two phase goals
and a `PathfinderGoalRandomStroll` by hand, all three movement goals on mutex bit 1 so only one of
them ever drives the navigator.

If no `StealableProvider` is registered — which is the case in `star-expedition`, which has no
eggs — the thief idles. It must not misbehave or throw.

### `AcidSpitter`

A ranged goal lobs a vanilla `EntityPotion` carrying a slowness splash potion, **and deals its own
damage**.

The potion constructor is a trap: the six-argument
`EntityPotion(World, EntityLiving, double, double, double, ItemStack)` that the first draft of this
spec used **does not exist** in this jar. The only overloads are `(World)`,
`(World, EntityLiving, ItemStack)` and `(World, double, double, double, ItemStack)`. What the
implementation does is:

```java
EntityPotion potion = new EntityPotion(world, this, CraftItemStack.asNMSCopy(potionStack));
potion.shoot(dx, dy, dz, 1.5F, 1.0F);
world.addEntity(potion);
```

The `(World, EntityLiving, ItemStack)` overload delegates to
`EntityProjectile(World, EntityLiving)`, which records `shooter`, records
`projectileSource = shooter.getBukkitEntity()` (safe — finding 1 gives a real `CraftZombie`, which
is a `LivingEntity` and therefore a `ProjectileSource`) and spawns the potion at
`(shooter.locX, shooter.locY + shooter.getHeadHeight() - 0.1, shooter.locZ)`. It leaves the motion
at zero, so `EntityProjectile.shoot(double, double, double, float, float)` is mandatory — without
it the potion drops straight down at the mob's feet.

The damage is the goal's, not the potion's. `EntityPotion.a(MovingObjectPosition, List<MobEffect>)`
grows its bounding box by `(4, 2, 4)`, collects the living entities inside it and applies the
`MobEffect`s to them; its only `damageEntity` call is the one inside
`MobEffectList.applyInstantEffect`, which slowness never reaches because slowness is not an instant
effect. So the goal applies `DamageSource.mobAttack(this)` directly before throwing. The damage is
applied on every shot the mob manages to *aim* — the same range and line-of-sight check the shot
uses — because a hit cannot be confirmed at throw time: vanilla inaccuracy and gravity mean the
potion reports nothing back to the shooter.

The trade-off: no bespoke acid projectile visuals. Accepted.

### `MagmaBrute`

Overrides `B(Entity)`. After a landed hit, plants fire on ground-level air blocks around the
victim's position, and also ignites on a 20-tick cooldown from its own goal while it has a target,
so a sustained fight keeps laying burning ground. Each planted block is recorded as a packed block
key with an expiry and cleared in `i()`. Pure block changes, fully client-visible.

There is **no** `EnumBlockProperty` and **no** `Block.defaultBlockData(...)` in this jar — there is
no `v1_12_R1.properties` package at all. Fire is obtained from the `public final` default-state
accessor on `Block` and placed with the three-argument world setter:

```java
IBlockData fire = Blocks.FIRE.getBlockData();
world.setTypeAndData(position, fire, 3);          // bit 0 = notify neighbours, bit 1 = notify clients
// and, on expiry, only while the block is still fire:
world.setTypeAndData(position, Blocks.AIR.getBlockData(), 3);
```

`World.setTypeAndData(BlockPosition, IBlockData, int)` is the verified signature (there are also
four- and five-argument overloads).

The brute is also **fire-immune**: `damageEntity(DamageSource, float)` returns `false` for
`DamageSource.FIRE` and `DamageSource.LAVA`. At melee range it stands inside the disc it just wrote,
and `EntityZombie.B(Entity)` propagates fire to its victim through `EntityCombustByEntityEvent`, so
rejecting the damage is the only fix that covers the self-inflicted case and unrelated arena fire
alike.

### `AlienBruiser`

Overrides `B(Entity)`:

1. `super.B(target)` — the inherited damage application. See
   [Melee damage chain](#melee-damage-chain-verified) for what `super` actually resolves to.
2. Golem-style knockback, normalised away from the bruiser and applied via
   `target.f(dx * strength, 0.35, dz * strength)`.
3. `((EntityHuman) target).foodData.exhaustionLevel += 0.1f`.

`Entity.f(double, double, double)` is this fork's knockback method — it adds to `motX`/`motY`/`motZ`
and sets the `public boolean impulse` flag. It is **not** a rename of a vanilla `a(ddd)`: `Entity`
has no `a(double, double, double)` at all, and vanilla 1.12.2's knockback is `b(ddd)`.

Step 3 is the only way to apply exhaustion: it is server-side NMS state with no Bukkit API.
0.1f is the sprinting cost, so a bruiser hit drains the victim's sprint.

### `AlienIfrit`

Fires `new EntitySmallFireball(world, this, dx, dy, dz)` at the target on a 50-tick cooldown, out
to 20 blocks and no closer than 4. That constructor eagerly calls `shooter.getBukkitEntity()`,
which is safe here because finding (1) gives us a real `CraftZombie` that is a `ProjectileSource`,
and it stores the direction via `setDirection(..)`, which is what drives the fireball's motion — no
separate `shoot(..)` call is needed.

The 4-block minimum is a hold-fire, **not** a kite. Nothing backs the ifrit away from a target that
closes the distance: `PathfinderGoalRandomStroll` picks a random nearby point, which is wandering
rather than retreating, and no retreat goal exists because a genuine one would need a new goal
class. Inside 4 blocks the ifrit simply stops shooting and stands there.

### Melee damage chain (verified)

This is easy to get wrong, so it is recorded here in full. `PathfinderGoalMeleeAttack` reaches
damage through a virtual `B(Entity)`, and the interesting part is which body actually runs:

1. `PathfinderGoalMeleeAttack` calls `invokevirtual EntityCreature.B(Entity)`.
2. `B(Entity)` is declared on `EntityLiving`, but **overridden on both `EntityMonster` and
   `EntityZombie`**. Virtual dispatch therefore never reaches the `EntityLiving` body — it lands
   on `EntityZombie.B(Entity)`, whose first instruction is
   `invokespecial EntityMonster.B(Entity)`.
3. `EntityMonster.B(Entity)` reads `GenericAttributes.ATTACK_DAMAGE` via `getAttributeInstance`,
   fires Diamondden's `EntityBaseAttackDamageEvent` (taking `getDamage()` back from it) and
   `GetPvpVersionEvent`, then builds `DamageSource.causeMobDamage(attacker)` and calls
   `Entity.damageEntity(source, amount)` — which is where the standard Bukkit
   `EntityDamageByEntityEvent` is fired.
4. Back in `EntityZombie.B(Entity)`, on a landed hit, the zombie-specific extra runs: it
   propagates fire to the victim through `EntityCombustByEntityEvent`.

The `EntityLiving.B(Entity)` base body is `z(entity); return false;` — so reading *that* body gives
the false impression that melee deals no damage at all on a `EntityZombie` subclass. It is dead
code for this hierarchy.

This is the damage path for both `MagmaBrute` and `AlienBruiser`, and therefore also where
`AbstractEntity.ATTACK_DAMAGE` tuning from `AlienMobProfile` actually takes effect.

## Host integration

Two interfaces keep the library event-agnostic.

```java
public interface StealableProvider {
    Optional<Stealable> findStealable(AbstractEntity thief, double radius);
    void onStolen(Stealable stealable);
    void onDropped(Stealable stealable, Location location);
    void onExpired(Stealable stealable);
}

public interface AlienDeathListener {
    void onAlienDeath(AbstractEntity alien, EntityHuman killer);
}
```

`AlienDeathListener` lets an arena credit `KILLED_ALIENS`, which `StarExpeditionPlayer`
already registers but nothing currently uses. The killer is read from
`DamageSource.getEntity()`.

## Player damage model

Per the decision for this change: **players damage mobs with the gun only.** The gun is a
server-side hitscan with an `entityHitHandler` hook, which `galacticboss` already uses via
`HydraService.handleGunHit`. On death the mob despawns silently — no drops, no XP.

Mobs still damage players, through their abilities. That is a separate concern.

## Error handling

- A missing `StealableProvider` disables the thief's hunt phase; it does not throw.
- Host callbacks are invoked defensively; a throwing host must not break the mob's tick.
- The `Stealable` handle is opaque to the library — the host owns the lifecycle of whatever
  was stolen.

## Verification

The claim that "this repository has no test infrastructure" is **false** and is retracted here.
The `plugin` module declares `org.junit.jupiter:junit-jupiter:5.11.4`,
`org.junit.platform:junit-platform-launcher:1.11.4`, `org.mockito:mockito-core:5.14.2` and
`gg.cristalix:diamondpaper:1.4.16`, and `plugin/src/test` holds 6 test classes. The `event-plugin`
module, by contrast, has no test dependencies at all and its `src/test/java` is empty.

Those `plugin` tests are currently **unrunnable**, because the `:plugin` module does not compile —
see [Build status](#build-status). They were neither run nor extended by this work.

What was actually done to verify this change:

- **Compilation of the new package against the real `:event-plugin` compile classpath, with
  JDK 25.** Since `:event-plugin:compileJava` cannot be reached (`:plugin` fails first), the new
  package was compiled directly with `javac` against the classpath Gradle resolves for
  `:event-plugin`'s `main` source set. It compiles clean. This is the only automated gate that was
  available.
- **Static verification of every NMS signature against `diamondpaper-1.5.4.jar`** via `javap`, and
  of every method *body* the design depends on via `javap -c`. The
  [Verified NMS reference](#verified-nms-reference) below is the result of that pass, not of
  guesswork. It found and corrected roughly twenty errors in the first draft of this document.
- **Runtime behaviour is entirely unverified.** NMS mobs cannot be unit-tested without a live
  Minecraft server: the constructors need a real `World`, the goal selector needs a running tick
  loop, and the entity tracker needs a connected client. Pathfinding, projectile trajectories, fire
  placement, knockback and the egg-theft loop all need a live server with players, which cannot be
  run here. See the [Manual Runtime Checklist](#manual-runtime-checklist).

## Build status

`./gradlew :event-plugin:compileJava` **does not pass**, for a reason entirely outside this work:

```
plugin/src/main/java/dev/matswuuu/simulator/alien/AlienSimulatorModule.java:75: error: cannot find symbol
import dev.matswuuu.simulator.guide.GuideRequirementListener;
                                   ^
  symbol:   class GuideRequirementListener
  location: package dev.matswuuu.simulator.guide
```

The framework SNAPSHOT `dev.matswuuu.simulator:plugin:1.0.0-SNAPSHOT` renamed
`dev.matswuuu.simulator.guide.GuideRequirementListener` to
`GuideRequirementDelegateListener` (the jar contains only the `Delegate` name; there is no
`GuideRequirementListener` class), and the pre-existing `plugin` source still imports the old name
at line 75 and constructs it at line 188. Because `event-plugin` declares
`implementation(project(":plugin"))`, Gradle fails on `:plugin:compileJava` before it ever reaches
the new code.

**This is an open, unrelated break owned by the `:plugin` module. It was not fixed by this work and
is not part of it.** It must be fixed separately before `./gradlew :event-plugin:build` or
`./gradlew build` can be used as a gate.

## Deployment constraints

Two server-side settings silently disable this system. Both were found during review and neither
is under the control of the code.

- **`PaperConfig.betterPathfinders` is a live landmine.** `EntityInsentient.doTick()` branches on
  it: when `true` it ticks `betterTargetSelector`, `betterGoalSelector` and
  `betterAdditionalGoalSelector` **instead of** `targetSelector` and `goalSelector`. Every goal in
  this system is added to the vanilla selectors, so enabling that server option would turn off the
  AI of all five mobs — they would still tick, walk and take damage, but never think. It defaults
  to `false` (verified in `PaperConfig.<clinit>`), so this only bites if someone turns it on.

- **Mobs must never be routed through a mob spawner.** `EntityInsentient.doTick()` early-returns
  while `Entity.fromMobSpawner` is set, skipping the goal selectors, the navigation tick and the
  look controller tick alike — the `lookController.a()` call is at offset 426, long after the
  return at offset 75. The flag is a `public boolean` on `Entity`, left `false` by default, and the
  intended construction path `world.addEntity(mob)` never touches it, so mobs built that way are
  fine. The one writer is `MobSpawnerAbstract`, which sets it on the mob it creates when
  `SpigotWorldConfig.nerfSpawnerMobs` is on — so a mob spawned by a vanilla spawner is a statue, and
  on a server with `nerfSpawnerMobs` disabled the constraint does not bite. (There is no
  `EntitySpawnerMob` class in this jar; the spawner logic is `MobSpawnerAbstract`.)

## Known platform constraint: mobs are not persisted

An unregistered NMS subclass is never chunk-serialised. The chain, all verified against
`diamondpaper-1.5.4.jar`:

```java
// Entity.d(NBTTagCompound) — the chunk-save entry
public boolean d(NBTTagCompound tag) {
    if (!this.isNeedSave()) return false;
    String id = this.getSaveID();                       // null for an unregistered subclass
    if (this.dead || id == null || this.isPassenger()) return false;   // never reaches save(tag)
    tag.setString("id", id);
    this.save(tag);                                     // a(NBTTagCompound) lives inside here
    return true;
}
```

`getSaveID()` is `final` and returns `getMinecraftKeyString()`, which is filled in by
`getMinecraftKey()`, which asks `EntityTypes.getKey(Entity)`, which ends in
`EntityTypes.getName(Class)` → `RegistryMaterials.b(Object)`. That last call is a **plain
`Map.get`** on the registry's reverse map, so it only ever answers for a class the server knows.

The class-hierarchy fallback that lets an unregistered subclass borrow its parent's *numeric* id —
`InheritedRegistryMaterials.a(Class)`, the direction the spawn packet uses — exists only in the
id direction and has **no counterpart in the key direction**. That asymmetry is simultaneously why
the mob renders on the client and why it is never saved.

Registering a real save id is rejected by the design, because the client has no renderer for an
unknown entity id and the mob would be invisible to every player. Persistence is therefore out of
reach for this class, and the consequences belong to the host:

- **The host owns the mob's lifecycle.** It must spawn the mobs and re-create them itself after a
  chunk unload or a restart; there is no saved mob to come back.
- **The host owns the carried item.** If a thief is removed while carrying a stealable, no
  `onDropped` is ever called, so the host has to resolve the item itself. Nothing here rebuilds a
  carry from a location — there is no state to rebuild it from, and a rebuilt carry would hand a
  `null` handle back into the host.
- **The thief's speed boost needs no restore across a reload.** A re-created thief starts from the
  profile's movement speed, which is the unboosted value, so there is nothing to put back.

This is also why the `EggThief` NBT overrides were written and then **deleted as dead code**: the
chunk save never calls `save(tag)` for an unregistered subclass, so the write overrides could never
have run.

## Verified NMS reference

Exact signatures used, extracted via `javap` from `diamondpaper-1.5.4.jar`.

**Note: `PathfinderGoal` and friends live in the root `v1_12_R1` package, not
`v1_12_R1.pathfinder`.**

```java
// net.minecraft.server.v1_12_R1.EntityZombie
public EntityZombie(World);
public void r();                                    // registerGoals
public void i();                                    // onUpdate
public void n();                                    // the daylight-burn tick; calls p()
public boolean isDrowning();
public void convertToDrowned();
public boolean dr();                                // NOT the daylight gate: returns bB
public boolean p();                                 // the daylight gate; body is "return true"
public void p(boolean);                             // only writer of bB (drowned flag)
public boolean isBaby();  public void setBaby(boolean);
public EnumMonsterType getMonsterType();
public boolean B(Entity);                           // attackEntityAsMob
public void die(DamageSource);
public float getHeadHeight();                       // float, not double

// net.minecraft.server.v1_12_R1.EntityLiving
public void die(DamageSource);
public void dropDeathLoot(boolean, int);
public void dropEquipment(boolean, int);
public boolean isDropExperience();
public EntityLiving getAttributeInstance(IAttribute);
public AttributeMapBase getAttributeMap();
public void addEffect(MobEffect);
public boolean hasLineOfSight(Entity);

// net.minecraft.server.v1_12_R1.EntityInsentient
public PathfinderGoalSelector goalSelector;          // public field
public PathfinderGoalSelector targetSelector;        // public field
public NavigationAbstract navigation;                // public field
public final ControllerLook lookController;          // NOT EntityLookHelper — no such class
public EntityLiving goalTarget;
public boolean fromMobSpawner;                       // declared on Entity; doTick() early-returns
public final void doTick();
public void initAttributes();
public void setNoAI(boolean);
public EntityLiving getGoalTarget();
public void setGoalTarget(EntityLiving);

// net.minecraft.server.v1_12_R1.PathfinderGoal
public int a;                                       // the mutex-bit field
public PathfinderGoal();
public abstract boolean a();                         // the only abstract method
public boolean b();                                  // continuation: body is "return this.a()"
public boolean g();                                  // body is "return this.isInterrupting()"
public boolean isInterrupting();                     // hardcoded "return true"
public void c();  public void startExecuting();
public void d();  public void onTaskReset();
public void e();  public void updateTask();
public void setMutexBits(int);  public int getMutexBits();
public void a(int);                                  // obfuscated setMutexBits — same field
public int h();                                      // obfuscated getMutexBits — same field

// net.minecraft.server.v1_12_R1.PathfinderGoalSelector
public void a(int priority, PathfinderGoal goal);    // addGoal
public void clear();
public int g;                                        // aggregate mask of the RUNNING goals' bits
public boolean b(int bits);                          // (g & bits) > 0
public void c(int bits);                             // g |= bits
public void d(int bits);                             // g &= ~bits
public void a(int bits, boolean flag);
public boolean a(PathfinderGoalSelectorItem);        // continuation: goal.b() -> a()
public boolean b(PathfinderGoalSelectorItem);        // the selection predicate
public boolean a(PathfinderGoalSelectorItem a,
                  PathfinderGoalSelectorItem b);     // (a.goal.h() & b.goal.h()) == 0

// net.minecraft.server.v1_12_R1.NavigationAbstract
public boolean a(double x, double y, double z, double speed);
public PathEntity l();                               // getCurrentPath
public boolean j();  public boolean o();  public boolean q();   // path-complete candidates
public void m();                                     // void NO-OP — this is NOT an isDone check

// net.minecraft.server.v1_12_R1.GenericAttributes
public static final IAttribute maxHealth, FOLLOW_RANGE, MOVEMENT_SPEED,
        ATTACK_DAMAGE, ATTACK_SPEED, KNOCKBACK_RESISTANCE, ARMOR, LUCK;

// net.minecraft.server.v1_12_R1.Entity
public float width;                                  // public
public boolean impulse;                              // public boolean, set by f(ddd)
public void f(double x, double y, double z);         // knockback; no a(ddd) exists on Entity
public double h(Entity);                             // squared distance
public CraftEntity getBukkitEntity();                // org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity
public abstract void a(NBTTagCompound);              // readAdditionalSaveData
public abstract void b(NBTTagCompound);              // writeAdditionalSaveData
public NBTTagCompound save(NBTTagCompound);          // returns the tag, NOT void
public void f(NBTTagCompound);                       // loadData
public boolean d(NBTTagCompound);                    // chunk-save entry; false when getSaveID() is null
public final String getSaveID();
public String getMinecraftKeyString();
public MinecraftKey getMinecraftKey();

// net.minecraft.server.v1_12_R1.EntityHuman
public FoodMetaData foodData;                        // public field (class is FoodMetaData)

// net.minecraft.server.v1_12_R1.FoodMetaData
public float exhaustionLevel;                        // public field (there is no FoodStats)

// net.minecraft.server.v1_12_R1.ControllerLook
// reachable as EntityInsentient.lookController; EntityLookHelper does not exist in this jar
public void a(Entity target, float yawSpeed, float pitchSpeed);   // look at an entity
public void a(double x, double y, double z, float yaw, float pitch);  // note: two doubles first
public void a();                                     // the per-tick look tick

// net.minecraft.server.v1_12_R1.EntityDamageSource
public Entity getEntity();

// net.minecraft.server.v1_12_R1.EntityProjectile
public EntityProjectile(World, EntityLiving);        // sets shooter + projectileSource, eye position
public void shoot(double dx, double dy, double dz, float speed, float inaccuracy);

// net.minecraft.server.v1_12_R1.EntityPotion
public EntityPotion(World);
public EntityPotion(World, EntityLiving, ItemStack); // motion stays zero — shoot(..) supplies it
public EntityPotion(World, double, double, double, ItemStack);
public void setItem(ItemStack);
// NOTE: there is NO EntityPotion(World, EntityLiving, double, double, double, ItemStack).

// net.minecraft.server.v1_12_R1.EntitySmallFireball
public EntitySmallFireball(World, EntityLiving, double, double, double);

// net.minecraft.server.v1_12_R1.MobEffects
public static final MobEffectList SLOWER_MOVEMENT;   // note: MobEffectList, not MobEffect

// net.minecraft.server.v1_12_R1.MobEffect
public MobEffect(MobEffectList, int duration, int amplifier, boolean splash, boolean ambient);

// net.minecraft.server.v1_12_R1.Block / net.minecraft.server.v1_12_R1.World
public final IBlockData getBlockData();              // the default state; NO defaultBlockData(..)
public boolean setTypeAndData(BlockPosition, IBlockData, int flags);   // also 4- and 5-arg
public boolean h(BlockPosition);                     // canSeeSky(BlockPosition)
public boolean D();                                  // isDaytime

// net.minecraft.server.v1_12_R1.Blocks
public static final BlockFire FIRE;  public static final Block AIR;

// net.minecraft.server.v1_12_R1.EntityTypes
public static final RegistryMaterials<MinecraftKey, Class<? extends Entity>> b;  // runtime: InheritedRegistryMaterials

// net.minecraft.server.v1_12_R1.PaperConfig (com.destroystokyo.paper)
public static boolean betterPathfinders;             // default false; see Deployment constraints
```

There is **no** `net.minecraft.server.v1_12_R1.EnumBlockProperty` and no `v1_12_R1.properties`
package in this jar, so there is no `defaultBlockData(EnumBlockProperty.AGE, 0)`. Use
`Blocks.FIRE.getBlockData()`.

Vanilla goals used, with their constructors, and the **mutex bit each one claims in its own
constructor** (`PathfinderGoal.h()` and `getMutexBits()` are aliases for the same field, and
vanilla goals set it through the obfuscated `PathfinderGoal.a(int)` rather than
`setMutexBits(int)` — all three write field `a:I`):

```java
PathfinderGoalFloat              (EntityInsentient)                                  // bit 4
PathfinderGoalRandomLookaround   (EntityInsentient)                                  // bit 3
PathfinderGoalLookAtPlayer       (EntityInsentient, Class<? extends Entity>, float)  // bit 2
PathfinderGoalRandomStroll       (EntityCreature, double)                            // bit 1
PathfinderGoalMoveTowardsTarget  (EntityCreature, double speed, float range)         // bit 1
PathfinderGoalMeleeAttack        (EntityCreature, double speed, boolean)             // bit 3
PathfinderGoalHurtByTarget       (EntityCreature, boolean, Class<?>...)
PathfinderGoalNearestAttackableTarget<T extends EntityLiving>
                                (EntityCreature, Class<T>, boolean)
```

There is **no** `PathfinderGoalMoveToTarget` in this jar — the class is
`PathfinderGoalMoveTowardsTarget`, and `HostileGoals.installRanged` depends on it.

### The selection rule, decoded

`PathfinderGoalSelector.b(PathfinderGoalSelectorItem)` decides whether a candidate may start. The
decoded body:

1. If no goal is running at all, admit the candidate.
2. **`if (b(candidate.goal.h())) return false;`** — i.e. `if ((g & candidateBits) > 0) reject`.
   **The mutex test runs *before* any priority comparison.** A bit collision with the aggregate mask
   of the currently running goals blocks the candidate outright, no matter how favourable its
   priority is.
3. Otherwise, for each running goal `other != candidate`:
   - if `candidate.b < other.b` (the candidate is strictly better), it is admitted as soon as
     `other.goal.g()` — i.e. `isInterrupting()` — returns `true`. And
     `PathfinderGoal.isInterrupting()` is a hardcoded `return true`, so a default running goal never
     yields and the better-priority candidate always wins.
   - if `candidate.b >= other.b` (not strictly better), it is admitted only if
     `a(candidate, other)`, i.e. `(candidate.goal.h() & other.goal.h()) == 0` — the two do not share
     a mutex bit.
4. Admit.

Two consequences worth writing down:

- **Bit 8 is unclaimed by any vanilla goal on this server.** Custom ability goals that need to run
  *alongside* the shared hostile set must use it, and it is exposed as
  `AlienGoal.FREE_MUTEX_BIT`. Claiming a low bit instead would not merely lose a priority contest —
  it would be blocked outright by step 2.
- **Sharing one bit is how you serialise navigation.** Three of the thief's movement goals all sit
  on bit 1 so only one of them ever drives the navigator; a strictly better priority still evicts a
  running goal on that bit, which is what lets the thief displace its own wander goal.

## Framework API used

```java
// dev.matswuuu.simulator.util.ModelDisplayUtils — has an NMS overload
public static void applyModel(net.minecraft.server.v1_12_R1.Entity, EntityModelDisplay);
```

## Manual Runtime Checklist

**Nothing below has been run.** There is no test infrastructure covering this package — see
[Verification](#verification) — and NMS mobs cannot be unit-tested at all: the constructors need a
real `World`, the goal selector needs a running tick loop, and the entity tracker needs a connected
client. This checklist needs a live event server with a player connected, on a chunk that is loaded
and visible.

Before starting, confirm the two [Deployment constraints](#deployment-constraints):
`PaperConfig.betterPathfinders` is `false`, and the mobs are built by the host rather than spawned
by a mob spawner. If either is wrong, **every** check below fails at once and the failures look
like a completely dead AI.

### Construction and visibility

- [ ] Construct a mob as `new X(world)`, then `applyProfile(AlienMobProfile.defaults())`, then
      `world.addEntity(mob)`. `applyProfile` is the **only** supported way to apply tuning — there
      is deliberately no `setProfile`, because a plain field setter would silently produce a mob
      with default attributes, no Bedrock model and no display name.
- [ ] The mob is **visible** to a connected client. It is sent as a plain zombie on the wire, so
      if it is invisible the cause is an `EntityTypes` lookup or the spawn packet, not the AI.
- [ ] The mob renders with its Bedrock model (`EntityModelDisplay`), not as a vanilla zombie.
- [ ] Its display name is visible above it.

### Vanilla zombie quirks

- [ ] The mob does **not** catch fire under a sky-lit sky. This is the `p()` override; a mob that
      burns is the `dr()` bug from the first draft of this spec.
- [ ] The mob does not convert to a drowned when put in water.
- [ ] The mob is silent — no hurt, death, ambient or step sounds.

### `MagmaBrute`

- [ ] Melee a player: fire appears on the ground around the victim, on air blocks resting on solid
      ground, and it does not replace solid terrain.
- [ ] Fire is removed on schedule (200 ticks) and only if the block is *still* fire — a player who
      breaks the block is not fought with by the cleanup.
- [ ] A sustained fight keeps laying fire on a 20-tick cooldown, not just on the first swing.
- [ ] **The brute itself takes no damage from the fire it plants.** It also does not take fire
      damage from anything else in the arena.

### `AlienBruiser`

- [ ] Melee a player: strong knockback, visibly golem-scale.
- [ ] The player's hunger drains faster than plain walking — one hit costs roughly a second of
      sprint.
- [ ] The player still takes the hit's damage. This is the trap from
      [Melee damage chain](#melee-damage-chain-verified): reading `EntityLiving.B` suggests melee
      deals nothing, and the `ATTACK_DAMAGE` profile value appears to be ignored.

### `AcidSpitter`

- [ ] A thrown potion applies **slowness** (II, 60 ticks) on splash.
- [ ] The mob deals its **own** damage alongside the potion. The vanilla `EntityPotion` never
      damages anything for a slowness potion, so a spitter that only debuffs is the
      "damage is missing" bug.
- [ ] The mob keeps its distance instead of walking into melee, and does not shoot through walls.
- [ ] It is noticeably harder to pin down with sustained strafing than it looks like it should be —
      that is *correct*: the cooldown is deliberately not re-seeded on goal restart.

### `AlienIfrit`

- [ ] Fireballs spawn, travel in an arc, and ignite what they hit.
- [ ] The mob closes distance on a distant target (the `PathfinderGoalMoveTowardsTarget` approach
      goal from the ranged set).
- [ ] Inside 4 blocks it **stops firing** and stands there. It does *not* back away — that is
      expected, not a bug; there is no retreat goal.
- [ ] Same strafing note as the spitter: a short interruption must not cost it the whole cooldown.

### `EggThief` — with a `StealableProvider` registered

- [ ] It finds a stealable within 24 blocks, walks to it, stops ~1.5 blocks short, and calls
      `onStolen`.
- [ ] It flees from the nearest player, visibly faster (movement speed × 1.6).
- [ ] Killing it while carrying calls `onDropped` **with the death location**, exactly once — and
      never `onExpired` for the same item.
- [ ] Letting the 30-second countdown run out calls `onExpired`.
- [ ] After the countdown it rests ~2 seconds and then **steals again**. A thief that stops after
      its first carry is the missing `FINISHED` → `HUNTING` transition.
- [ ] Two thieves do not both chase the same handle.

### `EggThief` — with **no** provider

- [ ] It idles and wanders, and logs nothing. This is the normal state for `star-expedition`.

### Death and despawn

- [ ] A gun kill fires `onAlienDeath` with the shooting player, read from
      `EntityDamageSource.getEntity()`.
- [ ] Nothing drops: no loot, no XP, and the mob despawns silently.
- [ ] A non-player kill fires no `onAlienDeath` and does not throw.

### Host robustness

- [ ] A `StealableProvider` that throws on every method degrades the thief's behaviour and logs
      through the server logger, but the server tick is unaffected.
- [ ] An `AlienDeathListener` that throws does **not** wedge the mob: it must still die and
      despawn. This is the one that bites hardest — `die()` runs before `super.die(source)`, so an
      uncontained throw means the dead flag is never set and the same exception repeats every tick,
      leaving an undeletable mob and a flooded console.

### Expected, not a bug

- [ ] **Mobs disappear on chunk unload.** This is
      [Known platform constraint: mobs are not persisted](#known-platform-constraint-mobs-are-not-persisted):
      an unregistered NMS subclass has no save id, so the chunk save writes nothing. The host must
      re-create the mob.
- [ ] A thief removed while carrying never produces an `onDropped`. The host owns the item.
