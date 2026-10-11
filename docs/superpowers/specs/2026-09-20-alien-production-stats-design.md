# Alien Production Stats Service — Design

Date: 2026-09-20
Status: proposed (awaiting review)
Module: `plugin` (server-only; no commons/mod changes in v1)

## 1. Goal

New service that calculates each player's alien ethereum-production statistics,
stores a per-factory-slot snapshot, and exposes helpers to aggregate by world
and player-total over configurable time periods.

Requirements from request:
- responsible for calculating player alien production statics and effectively store it
- handle different time periods (day, 1h, 1m, etc.)
- copy real ethereum production logic
- store such data for each alien in factory slot
- helper methods to calculate this data for world + total

## 2. Source of truth (real production logic)

`plugin/.../alien/AlienService.java` is the sole owner today:

- Live tick (1/sec, `AlienSimulatorModule:188`):
  `amount = player.calculate(alien.productionAmount, PRODUCTION_AMOUNT)`,
  double roll `getStatValue(DOUBLE_CHANCE).lessThan(random) -> amount *= 2`,
  then auto-sell routes to `money`, else `addResource("ethereum", amount)`.
- Offline (`giveOfflineIncome`): expected-value form
  `amount = calculate(...) * (2 - doubleChance)`,
  `income = sum(perSecond) * offlineSeconds * offlineProductionPercent`.

The stats service MUST reuse the expected-value form so displayed numbers are
stable (no per-second lottery in UI):

```
expectedPerSecond(player, alien) =
    player.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT)
        .copy() * clamp(2 - doubleChance, 1, 2)
```

`doubleChance = player.getStatValue(DOUBLE_CHANCE).toDouble()`, clamped to
`[0, 1]`. `BigNumber` values are always `.copy()`ed before `multiply()` —
never mutate cached/player state.

Known quirk (out of scope, documented): live lottery comparison
`stat.lessThan(roll)` resolves to proc-chance `1 - doubleChance`, while the
offline/stats formula assumes `doubleChance`. If the inversion is ever fixed in
`AlienService`, this service picks it up automatically because both call the
same private helper (planned refactor extracts it; v1 duplicates 3 lines with
a TODO + unit test pinning the formula).

Only `production-amount` + `double-chance` feed the formula (same as live).
`income-multiplier` is currently inert in the ethereum path; if it is wired
into `AlienService` later, the same change applies here.

## 3. Architecture

```
HUD / menus (future)
    |
AlienProductionStatsService  (pure calc + L1/L2 cache orchestration)
    |-- ProductionStatsCalculator (static pure functions, no Bukkit)
    |-- ProductionStatsRepository (new Mongo collection, async)
    |-- ProductionStatsConfig (periods + TTL + collection name)
```

- `ProductionStatsCalculator`: `expectedPerSecond(player, alien)`,
  `forPeriod(perSecond, seconds) = perSecond.copy().multiply(seconds)`.
- `AlienProductionStatsService`: owns a Caffeine `Cache<UUID, PlayerStatsSnapshot>`
  (L1, `expireAfterWrite(cache-ttl-seconds)`), delegates persistence to repository (L2),
  exposes read + invalidate + persist APIs. Constructed manually in
  `AlienSimulatorModule.registerBeans()` (no DI framework in repo).
- `ProductionStatsRepository`: thin wrapper over
  `MongoModule.getDatabase().getCollection(collectionName)` (reactive driver),
  async `load(playerId)` / `save(snapshot)` with `BigNumberDocument`
  (mantissa/exponent) mapping. Fire-and-forget writes, never on the tick thread.
- No changes to `FactorySlot`, `Alien`, or `AlienSimulatorPlayerDocument` in v1.
  "Store for each alien in factory slot" is satisfied by snapshot entries keyed
  by `slot.getSlotId()` carrying `worldId + alienId/alienName/tier + perSecond`.

## 4. Configurable periods

New config class `ProductionStatsConfig`, key `simulator.alien.production-stats`:

```yaml
simulator:
  alien:
    production-stats:
      periods:
        - PT1M
        - PT1H
        - P1D
      cache-ttl-seconds: 2        # L1 staleness bound for UI reads
      persist-interval-seconds: 60 # throttled Mongo write cadence
      mongo-collection: "alien_production_stats"
```

- `periods: Set<Duration>` — period lengths, no names. ISO-8601 strings
  (`PT1M`, `PT1H`, `P1D`) are canonical; legacy plain numbers are read as
  seconds (`60` == `PT1M`). NOTE: the pre-Duration map shape
  (`per-minute: 60`, ...) is NOT accepted — config files must use the list
  shape. Operators may add e.g. `- P7D` without code changes.
- Per-second is always the base (not configurable); every period derives as
  `perSecond * seconds`.
- Registered in `AlienConfigModule.registerConfigs()` as
  `productionStatsConfig = service.registerConfig(ProductionStatsConfig.class, "simulator.alien.production-stats")`
  with `@NotEmpty` validation on `periods` and `@Positive` on TTL/interval.
- `ProductionPeriod` is NOT a hardcoded enum anymore; service returns
  `Map<String, BigNumber>` keyed by configured period name
  (plus `perSecond` base). Helper `get(player, slotId, periodName)` validates
  the name and throws `IllegalArgumentException` listing available periods.

## 5. Data model

```java
SlotProductionStats {
    int slotId; String worldId;
    UUID alienId; String alienName; int tier;
    BigNumber perSecond;              // expected value
    Map<String, BigNumber> byPeriod(String... names); // derived
}
WorldProductionStats  { String worldId; BigNumber perSecond; Map<String, BigNumber> byPeriod; }
TotalProductionStats  { BigNumber perSecond; Map<String, BigNumber> byPeriod; }
PlayerStatsSnapshot   { UUID playerId; long updatedAt; List<SlotProductionStats> slots; }
```

Mongo document (dedicated `alien_production_stats` collection, one per player, keyed by the
`playerId` string field via upsert query; uniqueness follows from the single upsert filter per player):

```json
{
  "playerId": "<uuid>",
  "updatedAt": 1726800000000,
  "slots": [
    { "slotId": 123, "worldId": "factory-1", "alienId": "<uuid>",
      "alienName": "...", "tier": 3,
      "perSecond": { "mantissa": 1.5, "exponent": 6 } }
  ]
}
```

World/total aggregates are NOT stored — derived on read by summing slot
`perSecond` (same rule as `AlienService`, which iterates slots, not worlds).
`BigNumber` persists via existing `BigNumberDocument` (mantissa/exponent).
Mapping is typed Jackson databind, not hand-written JSON:
`PlayerStatsDocument` / `SlotStatsDocument` (`from(...)` factories) for the
write path, plus lenient read (`readLenient` keeps well-formed slots and
skips malformed ones, requires `playerId`).

## 6. Service API

```java
AlienProductionStatsService(ConfigSupplier<ProductionStatsConfig> config,
                            ProductionStatsRepository repository)

BigNumber getExpectedPerSecond(AlienSimulatorPlayer player, Alien alien);
SlotProductionStats getSlotStats(AlienSimulatorPlayer player, int slotId); // null alien -> zero
WorldProductionStats getWorldStats(AlienSimulatorPlayer player, String worldId);
TotalProductionStats getTotalStats(AlienSimulatorPlayer player);
Map<String, BigNumber> expandPeriods(BigNumber perSecond); // all configured periods
BigNumber getForPeriod(Duration period); // perSecond * period (name lookup lives with the caller)

void invalidate(UUID playerId);                 // slot/alien/stat/perk/booster change
CompletableFuture<Void> persist(UUID playerId); // throttled Mongo write (single player)
void persistDirty();                            // persist sweep over dirty L1 entries (scheduled)
CompletableFuture<PlayerStatsSnapshot> load(UUID playerId); // login warm-up
```

Aggregation helpers iterate `player.getFactorySlots()` /
`player.getFactorySlots(worldId)` — the same accessors `AlienService` uses —
skip null aliens, sum `.copy()` values. Empty world/player yields zeros
(no division anywhere, rebirth-safe).

## 7. Caching & persistence flow (L1 + L2)

- **Read path (UI/HUD):** `getSlotStats/getWorldStats/getTotalStats` check L1
  snapshot; if missing or older than `cache-ttl-seconds`, recompute affected
  entries synchronously (pure calc, no I/O) and refresh `updatedAt`.
- **Write path (throttled):** periodic async task (every
  `persist-interval-seconds`, e.g. 60s) + on-quit hook persist dirty snapshots
  via `repository.save()`. NEVER write per tick or per UI read.
- **Login:** `load(playerId)` warms L1 from Mongo; if absent, compute fresh.
  Stale entries self-heal on next read because recompute uses live
  `player.calculate()` + current slots.
- **Invalidation:** `invalidate(playerId)` drops L1 entry. Call sites (v1):
  `IncubatorService` slot mutations (`moveAlienToFactory`, `mergeFactorySlots`,
  `applyEvolution`, `clearEvolution`, place/remove), rebirth handler, plus
  stat-affecting changes where practical (perk/booster apply). Missing an
  invalidation is safe (TTL recompute) but stale for up to TTL — hence 2s default.
- **Threading:** pure calc on caller thread (main or async); Mongo I/O on
  the module virtual-thread executor (`AbstractModule.executor`,
  `Thread.ofVirtual()` factory) via `CompletableFuture` with the
  `Executor` injected into the repository constructor; L1 is `ConcurrentHashMap`.

## 8. Wiring

- `AlienSimulatorModule.registerBeans()`: after `alienService` creation,
  `repository = new ProductionStatsRepository(c7xDatabase, objectMapper, productionStatsConfig, executor)`,
  `statsService = new AlienProductionStatsService(productionStatsConfig, repository)`;
  needs access to `MongoModule` instance (stored field or getter — currently
  `registerModule(new MongoModule(...))` discards the reference; keep it).
- Schedule persist sweep: `runTaskTimerAsync(plugin, statsService::persistDirty, 20L*interval, 20L*interval)`.
- Login warm-up + quit persist hooks in `AlienSimulatorPlayerInitializer`
  (`initializeData` / `destroy`) next to existing offline-income calls.
- `AlienSimulatorPlugin.init()`: register Jackson subtypes for new document
  classes if they go through `ObjectMapper` (else manual `Document` mapping in
  repository — preferred, avoids polymorphic-registry churn).
- No `commons`/`mod`/event-module changes in v1. HUD/menu wiring is future work
  calling the read API.

## 9. Error handling

- Unknown period name -> `IllegalArgumentException` with available names.
- Null alien / missing slot / empty world -> zero stats, never null/exception.
- Mongo down -> L1 keeps serving; `save/load` failures logged and swallowed
  (`CompletableFuture` exceptionally -> warn log); reads never block on Mongo.
- `BigNumber` overflow/NaN -> propagate as-is (same as live path); no special
  casing in v1.

## 10. Testing

Repo has zero tests; this feature adds the first:
- `ProductionStatsCalculatorTest`: expected-value formula (doubleChance 0/0.5/1,
  clamping), period expansion incl. custom periods map, copy-semantics (input
  not mutated).
- `AlienProductionStatsServiceTest`: per-slot/world/total aggregation, empty
  slots, multi-world split, invalidate+TTL recompute (fake clock or short TTL).
- `ProductionStatsRepositoryTest` (optional, testcontainers if available;
  else mapping-only unit test `toDocument/fromDocument`).
- Build: `./gradlew :plugin:build`. Mockito + JUnit5 test deps to add
  (plugin `build.gradle.kts`).

## 11. Non-goals (v1)

- No HUD/menu UI changes; no `ControlPanelMenuPayload`/`AlienInfoPayload` fields.
- No refactor of the live lottery inversion; formula parity only.
- No per-tick Mongo writes; no time-series/history beyond latest snapshot.
- No `income-multiplier` wiring; no auto-sell sink labeling beyond docs.
