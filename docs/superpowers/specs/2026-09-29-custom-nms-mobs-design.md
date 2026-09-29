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

2. **`EntityTypes.b` is an `InheritedRegistryMaterials`.**
   Verified: `new InheritedRegistryMaterials` → `putstatic b`. Its class→id lookup walks the
   hierarchy, so an **unregistered** subclass resolves to its parent's network id. Combined
   with (1), a `EntityZombie` subclass renders as a zombie on the client, and the Bedrock
   model swap then makes it look like an alien.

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
directly. Overriding only the named `shouldExecute()` would do nothing, so:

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
| `dr()` | `false` — suppress daylight burning |
| `F()`, `d(DamageSource)`, `cf()`, `dm()` | silence |
| `a(NBTTagCompound)` / `b(NBTTagCompound)` | persist carried state |

Hitbox resizing is **deferred**: `EntityZombie.setSize(float, float)` and `a(float)` are both
`final`. Nothing in the requirements needs a non-humanoid hitbox, and the byte datawatchers
can be written directly if one is needed later.

## Abilities

### `EggThief`

Three phases, driven by state.

1. **Hunt.** A goal asks the host `StealableProvider` for the nearest stealable within a
   radius, paths to it, and on arrival calls `provider.onStolen(...)`, enters the carry
   phase, and multiplies `GenericAttributes.MOVEMENT_SPEED`.
2. **Flee.** A flee goal picks a point away from the nearest player and navigates there.
3. **Countdown.** `i()` decrements a timer. On expiry, `provider.onExpired(...)`.

If the thief dies while carrying, `die()` calls `provider.onDropped(carried, location)`.

If no `StealableProvider` is registered — which is the case in `star-expedition`, which has no
eggs — the thief idles. It must not misbehave or throw.

### `AcidSpitter`

A ranged goal fires a vanilla `EntityPotion` carrying a slowness potion:
`new EntityPotion(world, this, dx, dy, dz, itemStack)`. This gives real damage *and* the
slowness with no custom projectile class, and therefore no client-visibility problem.

The trade-off: no bespoke acid projectile visuals. Accepted for now.

### `MagmaBrute`

Overrides `B(Entity)`. After a hit, plants `Material.FIRE` on ground blocks around the
victim's position. Each planted block is recorded with an expiry and cleared in `i()`. Pure
block changes, fully client-visible.

### `AlienBruiser`

Overrides `B(Entity)`:

1. `super.B(target)` — the inherited damage application.
2. Golem-style knockback, normalised away from the bruiser and applied via
   `target.f(dx * strength, 0.35, dz * strength)` — `Entity.f(double, double, double)` is the
   vanilla `knockback` method under a renamed signature in this fork.
3. `((EntityHuman) target).foodData.exhaustionLevel += 0.1f`.

Step 3 is the only way to apply exhaustion: it is server-side NMS state with no Bukkit API.
0.1f is the sprinting cost, so a bruiser hit drains the victim's sprint.

### `AlienIfrit`

Fires `new EntitySmallFireball(world, this, dx, dy, dz)`. That constructor eagerly calls
`shooter.getBukkitEntity()`, which is safe here because finding (1) gives us a real
`CraftZombie` that is a `ProjectileSource`.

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

The repository has **no test infrastructure** — no test dependencies, and all
`src/test/java` directories are empty. So:

- `./gradlew :event-plugin:build` must pass. That is the only automated gate available.
- Every NMS call is checked against signatures extracted from the actual
  `diamondpaper-1.5.4.jar` via `javap`.
- **Runtime behaviour is unverified.** Pathfinding, projectile trajectories, fire placement,
  knockback and the egg-theft loop all need a live server with players, which cannot be run
  here. A manual checklist is written alongside the code.

## Verified NMS reference

Exact signatures used, extracted via `javap` from `diamondpaper-1.5.4.jar`.

**Note: `PathfinderGoal` and friends live in the root `v1_12_R1` package, not
`v1_12_R1.pathfinder`.**

```java
// net.minecraft.server.v1_12_R1.EntityZombie
public EntityZombie(World);
public void r();                                    // registerGoals
public void i();                                    // onUpdate
public boolean isDrowning();
public void convertToDrowned();
public boolean dr();
public boolean isBaby();  public void setBaby(boolean);
public EnumMonsterType getMonsterType();
public boolean B(Entity);                           // attackEntityAsMob
public void die(DamageSource);
public double getHeadHeight();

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
public EntityLiving goalTarget;
public void initAttributes();
public void setNoAI(boolean);
public EntityLiving getGoalTarget();
public void setGoalTarget(EntityLiving);

// net.minecraft.server.v1_12_R1.PathfinderGoal
public PathfinderGoal();
public abstract boolean a();                         // the only abstract method
public void startExecuting();  public void updateTask();  public void onTaskReset();
public void setMutexBits(int);  public int getMutexBits();

// net.minecraft.server.v1_12_R1.PathfinderGoalSelector
public void a(int priority, PathfinderGoal goal);    // addGoal
public void clear();

// net.minecraft.server.v1_12_R1.NavigationAbstract
public boolean a(double x, double y, double z, double speed);
public PathEntity l();                               // getCurrentPath
public boolean m();                                  // isDone

// net.minecraft.server.v1_12_R1.GenericAttributes
public static final IAttribute maxHealth, FOLLOW_RANGE, MOVEMENT_SPEED,
        ATTACK_DAMAGE, ATTACK_SPEED, KNOCKBACK_RESISTANCE, ARMOR, LUCK;

// net.minecraft.server.v1_12_R1.Entity
public float width;                                  // public
public void f(double x, double y, double z);        // knockback (renamed vanilla a(ddd))
public double h(Entity);                             // squared distance
public boolean getBukkitEntity();
public abstract void a(NBTTagCompound);              // readAdditionalSaveData
public abstract void b(NBTTagCompound);              // writeAdditionalSaveData
public void save(NBTTagCompound);
public void f(NBTTagCompound);                       // loadData

// net.minecraft.server.v1_12_R1.EntityHuman
public FoodMetaData foodData;                        // public field

// net.minecraft.server.v1_12_R1.FoodMetaData
public float exhaustionLevel;                        // public field

// net.minecraft.server.v1_12_R1.EntityDamageSource
public Entity getEntity();

// net.minecraft.server.v1_12_R1.EntityPotion
public EntityPotion(World, EntityLiving, double, double, double, ItemStack);
public void setItem(ItemStack);

// net.minecraft.server.v1_12_R1.EntitySmallFireball
public EntitySmallFireball(World, EntityLiving, double, double, double);

// net.minecraft.server.v1_12_R1.MobEffects
public static final MobEffectList SLOWER_MOVEMENT;   // note: MobEffectList, not MobEffect

// net.minecraft.server.v1_12_R1.MobEffect
public MobEffect(MobEffectList, int duration, int amplifier, boolean splash, boolean ambient);
```

Vanilla goals used, with their constructors:

```java
PathfinderGoalFloat              (EntityInsentient)
PathfinderGoalRandomLookaround   (EntityInsentient)
PathfinderGoalLookAtPlayer       (EntityInsentient, Class<? extends Entity>, float)
PathfinderGoalRandomStroll       (EntityCreature, double)
PathfinderGoalMeleeAttack        (EntityCreature, double speed, boolean)
PathfinderGoalHurtByTarget       (EntityCreature, boolean, Class<?>...)
PathfinderGoalNearestAttackableTarget<T extends EntityLiving>
                                (EntityCreature, Class<T>, boolean)
```

## Framework API used

```java
// dev.matswuuu.simulator.util.ModelDisplayUtils — has an NMS overload
public static void applyModel(net.minecraft.server.v1_12_R1.Entity, EntityModelDisplay);
```
