# Alien Production Stats Service Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a production-stats service that computes expected ethereum yield per factory slot and aggregates it per world and player-total over configurable time periods, with snapshots cached in memory and persisted to a new Mongo collection.

**Architecture:** Pure calculator (expected-value copy of `AlienService` live formula) + service owning a `ConcurrentHashMap` L1 cache + repository persisting per-player snapshots to a new Mongo collection via the established c7x `upsert` pattern; periods come from a new `simulator.alien.production-stats` config section.

**Tech Stack:** Java 25, Gradle (`:plugin`), Lombok `@Data`, Jackson (`tools.jackson`), JUnit5 + Mockito (new test deps), c7x Mongo (`MongoModule.getC7xDatabase()`), existing `BigNumberDocument` for `BigNumber` persistence.

**Spec:** `docs/superpowers/specs/2026-09-20-alien-production-stats-design.md`

## Global Constraints

- Manual wiring only: `new` in `AlienSimulatorModule.registerBeans()`; no `@Inject`/`@Singleton`/DI annotations anywhere.
- `BigNumber` is mutable: always `.copy()` before `.multiply()`; never mutate values coming from player/alien/cache.
- Expected-value formula (copied from `AlienService.giveOfflineIncome`, NOT the per-tick lottery): `calculate(production, PRODUCTION_AMOUNT) * clamp(2 - doubleChance, 1, 2)`, `doubleChance` clamped to `[0, 1]`.
- Never do Mongo I/O on the server tick thread and never write per tick; persist on a 60s (configurable) async sweep + quit; reads serve from L1.
- All code comments, commit messages, and identifiers in English; follow existing package layout `dev.matswuuu.simulator.alien.alien.stats`.
- New base package for all v1 classes: `dev.matswuuu.simulator.alien.alien.stats`.

---

### Task 1: Configurable periods config

**Files:**
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsConfig.java`
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/alien/config/AlienConfigModule.java` (add supplier + registration)
- Test: `plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsConfigTest.java`

**Interfaces:**
- Consumes: `dev.matswuuu.config.ConfigurationService.registerConfig(Class, String)`, `ConfigSupplier<T>` (mirror `AlienConfigModule.java:47-55`).
- Produces: `ProductionStatsConfig.getPeriods(): Map<String, Long>`, `getCacheTtlSeconds(): long`, `getPersistIntervalSeconds(): long`, `getMongoCollection(): String`, `ConfigSupplier<ProductionStatsConfig> AlienConfigModule.getProductionStatsConfig()` — used by Tasks 5/6.

- [ ] **Step 1: Write the failing test**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

public class ProductionStatsConfigTest {

    @Test
    public void deserializesPeriodsFromYamlShape() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ProductionStatsConfig config = mapper.readValue(
                "{\"periods\":{\"per-minute\":60,\"per-hour\":3600,\"per-day\":86400},"
                + "\"cacheTtlSeconds\":2,\"persistIntervalSeconds\":60,"
                + "\"mongoCollection\":\"alien_production_stats\"}",
                ProductionStatsConfig.class);
        assertEquals(Map.of("per-minute", 60L, "per-hour", 3600L, "per-day", 86400L), config.getPeriods());
        assertEquals(2L, config.getCacheTtlSeconds());
        assertEquals("alien_production_stats", config.getMongoCollection());
    }

    @Test
    public void defaultPeriodsContainMinuteHourDay() {
        ProductionStatsConfig config = ProductionStatsConfig.defaults();
        assertEquals(60L, config.getPeriods().get("per-minute"));
        assertEquals(3600L, config.getPeriods().get("per-hour"));
        assertEquals(86400L, config.getPeriods().get("per-day"));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.ProductionStatsConfigTest"`
Expected: FAIL (class `ProductionStatsConfig` does not exist; also add test deps first — see Step 3 note).

- [ ] **Step 3: Add test dependencies + write minimal implementation**

First add to `plugin/build.gradle.kts` dependencies block:

```kotlin
testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
testImplementation("org.mockito:mockito-core:5.14.2")
```

Then create `ProductionStatsConfig.java`:

```java
package dev.matswuuu.simulator.alien.alien.stats;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class ProductionStatsConfig {

    @NotEmpty
    private Map<String, Long> periods = new LinkedHashMap<>(Map.of(
            "per-minute", 60L,
            "per-hour", 3600L,
            "per-day", 86400L
    ));
    @Positive
    private long cacheTtlSeconds = 2;
    @Positive
    private long persistIntervalSeconds = 60;
    @NotBlank
    private String mongoCollection = "alien_production_stats";

    public static ProductionStatsConfig defaults() {
        return new ProductionStatsConfig();
    }
}
```

Then in `AlienConfigModule.java` add field + registration (mirror lines 30-55):

```java
private ConfigSupplier<ProductionStatsConfig> productionStatsConfig;
// inside registerConfigs(), after alienConfig line:
this.productionStatsConfig = service.registerConfig(ProductionStatsConfig.class, "simulator.alien.production-stats");
```

`@Getter` on the class already generates `getProductionStatsConfig()`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.ProductionStatsConfigTest"`
Expected: PASS (both tests green).

- [ ] **Step 5: Commit**

```bash
git add plugin/build.gradle.kts plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsConfig.java plugin/src/main/java/dev/matswuuu/simulator/alien/config/AlienConfigModule.java plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsConfigTest.java
git commit -m "feat: add configurable production stats periods config"
```

### Task 2: Stats DTOs (slot / world / total / snapshot)

**Files:**
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/SlotProductionStats.java`
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/WorldProductionStats.java`
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/TotalProductionStats.java`
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/PlayerStatsSnapshot.java`
- Test: `plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/StatsDtoTest.java`

**Interfaces:**
- Consumes: `dev.matswuuu.simulator.number.BigNumber` (`copy()`, `multiply(double)`, `add(BigNumber)`, `new BigNumber(0)`), `ProductionStatsConfig` (Task 1).
- Produces: constructors/getters used by Tasks 3/4/5 — `new SlotProductionStats(slotId, worldId, alienId, alienName, tier, perSecond)`, `getPerSecond()`, `getForPeriod(config, periodName): BigNumber`, `getByPeriod(config): Map<String, BigNumber>`; `WorldProductionStats(worldId, perSecond)`, `TotalProductionStats(perSecond)` with same period helpers; `PlayerStatsSnapshot(playerId, updatedAt, slots)`.

- [ ] **Step 1: Write the failing test**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

public class StatsDtoTest {

    @Test
    public void slotExpandsConfiguredPeriodsWithoutMutatingBase() {
        ProductionStatsConfig config = ProductionStatsConfig.defaults();
        BigNumber base = new BigNumber(10);
        SlotProductionStats stats = new SlotProductionStats(7, "factory-1", UUID.randomUUID(), "Zorg", 3, base);
        Map<String, BigNumber> expanded = stats.getByPeriod(config);
        assertEquals(600.0, expanded.get("per-minute").toDouble(), 1e-9);
        assertEquals(36000.0, expanded.get("per-hour").toDouble(), 1e-9);
        assertEquals(864000.0, expanded.get("per-day").toDouble(), 1e-9);
        assertEquals(10.0, stats.getPerSecond().toDouble(), 1e-9);
    }

    @Test
    public void unknownPeriodThrowsWithAvailableNames() {
        SlotProductionStats stats = new SlotProductionStats(1, "w", UUID.randomUUID(), "Z", 1, new BigNumber(5));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> stats.getForPeriod(ProductionStatsConfig.defaults(), "per-week"));
        assertTrue(ex.getMessage().contains("per-minute"));
    }

    @Test
    public void worldAndTotalCarrySums() {
        WorldProductionStats world = new WorldProductionStats("factory-1", new BigNumber(30));
        assertEquals(30.0, world.getPerSecond().toDouble(), 1e-9);
        assertEquals(1800.0, world.getForPeriod(ProductionStatsConfig.defaults(), "per-minute").toDouble(), 1e-9);
        TotalProductionStats total = new TotalProductionStats(new BigNumber(50));
        assertEquals(50.0, total.getPerSecond().toDouble(), 1e-9);
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), System.currentTimeMillis(), List.of());
        assertTrue(snapshot.getSlots().isEmpty());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.StatsDtoTest"`
Expected: FAIL (DTO classes do not exist).

- [ ] **Step 3: Write minimal implementation**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Data
@AllArgsConstructor
public class SlotProductionStats {

    private int slotId;
    private String worldId;
    private UUID alienId;
    private String alienName;
    private int tier;
    private BigNumber perSecond;

    public BigNumber getForPeriod(ProductionStatsConfig config, String periodName) {
        Long seconds = config.getPeriods().get(periodName);
        if (seconds == null) {
            throw new IllegalArgumentException("Unknown production period '%s'. Available: %s"
                    .formatted(periodName, config.getPeriods().keySet()));
        }
        return perSecond.copy().multiply(seconds.doubleValue());
    }

    public Map<String, BigNumber> getByPeriod(ProductionStatsConfig config) {
        Map<String, BigNumber> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : config.getPeriods().entrySet()) {
            result.put(entry.getKey(), perSecond.copy().multiply(entry.getValue().doubleValue()));
        }
        return result;
    }
}
```

```java
package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@AllArgsConstructor
public class WorldProductionStats {

    private String worldId;
    private BigNumber perSecond;

    public BigNumber getForPeriod(ProductionStatsConfig config, String periodName) {
        Long seconds = config.getPeriods().get(periodName);
        if (seconds == null) {
            throw new IllegalArgumentException("Unknown production period '%s'. Available: %s"
                    .formatted(periodName, config.getPeriods().keySet()));
        }
        return perSecond.copy().multiply(seconds.doubleValue());
    }

    public Map<String, BigNumber> getByPeriod(ProductionStatsConfig config) {
        Map<String, BigNumber> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : config.getPeriods().entrySet()) {
            result.put(entry.getKey(), perSecond.copy().multiply(entry.getValue().doubleValue()));
        }
        return result;
    }
}
```

```java
package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@AllArgsConstructor
public class TotalProductionStats {

    private BigNumber perSecond;

    public BigNumber getForPeriod(ProductionStatsConfig config, String periodName) {
        Long seconds = config.getPeriods().get(periodName);
        if (seconds == null) {
            throw new IllegalArgumentException("Unknown production period '%s'. Available: %s"
                    .formatted(periodName, config.getPeriods().keySet()));
        }
        return perSecond.copy().multiply(seconds.doubleValue());
    }

    public Map<String, BigNumber> getByPeriod(ProductionStatsConfig config) {
        Map<String, BigNumber> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : config.getPeriods().entrySet()) {
            result.put(entry.getKey(), perSecond.copy().multiply(entry.getValue().doubleValue()));
        }
        return result;
    }
}
```

```java
package dev.matswuuu.simulator.alien.alien.stats;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
public class PlayerStatsSnapshot {

    private UUID playerId;
    private long updatedAt;
    private List<SlotProductionStats> slots;
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.StatsDtoTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/SlotProductionStats.java plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/WorldProductionStats.java plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/TotalProductionStats.java plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/PlayerStatsSnapshot.java plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/StatsDtoTest.java
git commit -m "feat: add production stats DTOs with configurable period expansion"
```

### Task 3: Pure calculator (copy of real ethereum logic)

**Files:**
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsCalculator.java`
- Test: `plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsCalculatorTest.java`

**Interfaces:**
- Consumes: `AlienSimulatorPlayer.calculate(BigNumber, String...)` (from `StatHolder`: `value.copy().multiply(product of stat values)`), `getStatValue(String): BigNumber`, `AlienStat.PRODUCTION_AMOUNT/DOUBLE_CHANCE`, `Alien.getProductionAmount()`.
- Produces: `static BigNumber expectedPerSecond(AlienSimulatorPlayer player, Alien alien)` — used by Task 5 and (later refactor) `AlienService.giveOfflineIncome`.

- [ ] **Step 1: Write the failing test**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

public class ProductionStatsCalculatorTest {

    private AlienSimulatorPlayer playerWith(double productionStat, double doubleChance, double baseProduction) {
        AlienSimulatorPlayer player = mock(AlienSimulatorPlayer.class);
        when(player.calculate(any(), eq(AlienStat.PRODUCTION_AMOUNT)))
                .thenAnswer(inv -> ((BigNumber) inv.getArgument(0)).copy().multiply(productionStat));
        when(player.getStatValue(AlienStat.DOUBLE_CHANCE)).thenReturn(new BigNumber(doubleChance));
        return player;
    }

    private Alien alienWith(double production) {
        Alien alien = mock(Alien.class);
        when(alien.getProductionAmount()).thenReturn(new BigNumber(production));
        return alien;
    }

    @Test
    public void noDoubleChanceMeansMultiplierOne() {
        BigNumber result = ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, 0.0, 100.0), alienWith(100.0));
        assertEquals(100.0, result.toDouble(), 1e-9);
    }

    @Test
    public void halfDoubleChanceMeansMultiplierOneAndHalf() {
        BigNumber result = ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, 0.5, 100.0), alienWith(100.0));
        assertEquals(150.0, result.toDouble(), 1e-9);
    }

    @Test
    public void productionStatMultipliesBeforeDoubleChance() {
        BigNumber result = ProductionStatsCalculator.expectedPerSecond(
                playerWith(2.0, 0.5, 100.0), alienWith(100.0));
        assertEquals(300.0, result.toDouble(), 1e-9);
    }

    @Test
    public void doubleChanceClampedToZeroOne() {
        assertEquals(200.0, ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, 5.0, 100.0), alienWith(100.0)).toDouble(), 1e-9);
        assertEquals(100.0, ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, -3.0, 100.0), alienWith(100.0)).toDouble(), 1e-9);
    }

    @Test
    public void doesNotMutateAlienProductionAmount() {
        Alien alien = alienWith(100.0);
        ProductionStatsCalculator.expectedPerSecond(playerWith(3.0, 0.5, 100.0), alien);
        verify(alien, atLeastOnce()).getProductionAmount();
        assertEquals(100.0, alien.getProductionAmount().toDouble(), 1e-9);
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.ProductionStatsCalculatorTest"`
Expected: FAIL (class does not exist).

- [ ] **Step 3: Write minimal implementation**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ProductionStatsCalculator {

    public BigNumber expectedPerSecond(AlienSimulatorPlayer player, Alien alien) {
        BigNumber amount = player.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT);
        double doubleChance = player.getStatValue(AlienStat.DOUBLE_CHANCE).toDouble();
        double clamped = Math.min(1.0, Math.max(0.0, doubleChance));
        return amount.multiply(2.0 - clamped);
    }
}
```

Note: `player.calculate()` already returns a fresh copy (`StatHolder.calculate` does `value.copy().multiply(...)`), and `multiply` mutates+returns in place, so `amount` here is safe to mutate. This mirrors `AlienService.giveOfflineIncome:91-93` exactly.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.ProductionStatsCalculatorTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsCalculator.java plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsCalculatorTest.java
git commit -m "feat: add pure production stats calculator mirroring ethereum formula"
```

### Task 4: Mongo repository (new collection)

**Files:**
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsRepository.java`
- Test: `plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsRepositoryTest.java`

**Interfaces:**
- Consumes: `MongoModule.getC7xDatabase()` (`ru.cristalix.core.database.nosql.mongo.MongoDatabase`), `ObjectMapper` (`tools.jackson.databind`), collection name from `ProductionStatsConfig.getMongoCollection()`, existing `dev.matswuuu.simulator.game.BigNumberDocument.from(BigNumber)/to(BN doc)`.
- Produces: `CompletableFuture<Void> save(PlayerStatsSnapshot)`, `CompletableFuture<PlayerStatsSnapshot> load(UUID playerId)` — used by Task 5. Failures are logged and swallowed (return completed futures), never thrown.

Before writing code, open these two reference points and mirror their exact method names: `simulator-core/plugin/.../battlepass/BattlePassService.java:115-140` (`getDatabase().createDocument()`, `upsert(collection, query, document)`) and the `MongoDatabase` class from the `ru.cristalix.core` dependency (check for a find/query method for the `load` path; if none exists, implement `load` via `requestReadonlyData`-style read on the same database object and fall back to an empty snapshot on any error).

- [ ] **Step 1: Write the failing test (mapping round-trip, no live Mongo)**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.UUID;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

public class ProductionStatsRepositoryTest {

    @Test
    public void snapshotSerializesPerSlotBigNumbers() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), 123L, List.of(
                new SlotProductionStats(7, "factory-1", UUID.randomUUID(), "Zorg", 3, new BigNumber(150)),
                new SlotProductionStats(9, "factory-1", UUID.randomUUID(), "Xen", 1, new BigNumber(25))));
        ObjectNode json = ProductionStatsRepository.toJson(mapper, snapshot);
        assertEquals(2, json.get("slots").size());
        assertEquals(7, json.get("slots").get(0).get("slotId").asInt());
        PlayerStatsSnapshot restored = ProductionStatsRepository.fromJson(mapper, json);
        assertEquals(snapshot.getPlayerId(), restored.getPlayerId());
        assertEquals(150.0, restored.getSlots().get(0).getPerSecond().toDouble(), 1e-9);
        assertEquals("factory-1", restored.getSlots().get(1).getWorldId());
    }

    @Test
    public void emptySnapshotRoundTrips() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), 0L, List.of());
        PlayerStatsSnapshot restored = ProductionStatsRepository.fromJson(mapper,
                ProductionStatsRepository.toJson(mapper, snapshot));
        assertTrue(restored.getSlots().isEmpty());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.ProductionStatsRepositoryTest"`
Expected: FAIL (class does not exist).

- [ ] **Step 3: Write minimal implementation**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class ProductionStatsRepository {

    private final MongoDatabase database;
    private final ObjectMapper objectMapper;
    private final ConfigSupplier<ProductionStatsConfig> config;

    public ProductionStatsRepository(MongoDatabase database,
                                     ObjectMapper objectMapper,
                                     ConfigSupplier<ProductionStatsConfig> config) {
        this.database = database;
        this.objectMapper = objectMapper;
        this.config = config;
    }

    public CompletableFuture<Void> save(PlayerStatsSnapshot snapshot) {
        return CompletableFuture.runAsync(() -> {
            try {
                ObjectNode json = toJson(objectMapper, snapshot);
                var document = database.createDocument().fromJson(objectMapper.writeValueAsString(json));
                var query = database.createDocument().put("playerId", snapshot.getPlayerId().toString());
                database.upsert(config.get().getMongoCollection(), query, document).join();
            } catch (Exception ex) {
                log.warn("Failed to persist production stats. playerId={}", snapshot.getPlayerId(), ex);
            }
        });
    }

    public CompletableFuture<PlayerStatsSnapshot> load(UUID playerId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                var query = database.createDocument().put("playerId", playerId.toString());
                var found = database.findOne(config.get().getMongoCollection(), query);
                if (found == null) {
                    return new PlayerStatsSnapshot(playerId, 0L, List.of());
                }
                ObjectNode json = (ObjectNode) objectMapper.readTree(found.toJson());
                return fromJson(objectMapper, json);
            } catch (Exception ex) {
                log.warn("Failed to load production stats. playerId={}", playerId, ex);
                return new PlayerStatsSnapshot(playerId, 0L, List.of());
            }
        });
    }

    static ObjectNode toJson(ObjectMapper mapper, PlayerStatsSnapshot snapshot) {
        ObjectNode root = mapper.createObjectNode();
        root.put("playerId", snapshot.getPlayerId().toString());
        root.put("updatedAt", snapshot.getUpdatedAt());
        ArrayNode slots = root.putArray("slots");
        for (SlotProductionStats slot : snapshot.getSlots()) {
            ObjectNode node = slots.addObject();
            node.put("slotId", slot.getSlotId());
            node.put("worldId", slot.getWorldId());
            node.put("alienId", slot.getAlienId().toString());
            node.put("alienName", slot.getAlienName());
            node.put("tier", slot.getTier());
            BigNumberDocument bn = BigNumberDocument.from(slot.getPerSecond());
            ObjectNode perSecond = node.putObject("perSecond");
            perSecond.put("mantissa", bn.getMantissa());
            perSecond.put("exponent", bn.getExponent());
        }
        return root;
    }

    static PlayerStatsSnapshot fromJson(ObjectMapper mapper, ObjectNode root) {
        UUID playerId = UUID.fromString(root.get("playerId").asText());
        long updatedAt = root.get("updatedAt").asLong(0L);
        List<SlotProductionStats> slots = new ArrayList<>();
        for (var node : root.withArray("slots")) {
            BigNumberDocument bn = new BigNumberDocument();
            bn.setMantissa(node.get("perSecond").get("mantissa").asDouble());
            bn.setExponent(node.get("perSecond").get("exponent").asLong());
            slots.add(new SlotProductionStats(
                    node.get("slotId").asInt(),
                    node.get("worldId").asText(),
                    UUID.fromString(node.get("alienId").asText()),
                    node.get("alienName").asText(),
                    node.get("tier").asInt(),
                    BigNumberDocument.to(bn)));
        }
        return new PlayerStatsSnapshot(playerId, updatedAt, slots);
    }
}
```

Adjustment rule: if the `MongoDatabase` class in the `ru.cristalix.core` dependency does not expose `findOne(collection, query)` / `Document.toJson()`, replace the `load` body with whatever single-document read that class offers (search the dependency sources for `find`), keeping the same signature and the empty-snapshot fallback. The `save` path (`createDocument().fromJson(...)` + `upsert(...)`) is verified against `MongoModule.serialize:78-81` and `BattlePassService:130-133` — keep it as-is.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.ProductionStatsRepositoryTest"`
Expected: PASS (mapping tests need no live Mongo; `save`/`load` compile against the c7x API).

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsRepository.java plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/ProductionStatsRepositoryTest.java
git commit -m "feat: add production stats mongo repository with snapshot mapping"
```

### Task 5: Service (per-slot store + world/total helpers + L1 cache)

**Files:**
- Create: `plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/AlienProductionStatsService.java`
- Test: `plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/AlienProductionStatsServiceTest.java`

**Interfaces:**
- Consumes: `ProductionStatsCalculator.expectedPerSecond` (Task 3), `ProductionStatsRepository.save/load` (Task 4), `ProductionStatsConfig` (Task 1), `AlienSimulatorPlayer.getFactorySlots()/getFactorySlots(worldId)`, `FactorySlot.getSlotId()/getWorldId()/getAlien()`, `Alien.getId()/getName()/getTier()`.
- Produces: wired in Task 6 — `getSlotStats(player, slotId)`, `getWorldStats(player, worldId)`, `getTotalStats(player)`, `invalidate(playerId)`, `persist(player)`, `persistDirty()`, `warmUp(player)`.

- [ ] **Step 1: Write the failing test**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class AlienProductionStatsServiceTest {

    private ConfigSupplier<ProductionStatsConfig> configSupplier;
    private ProductionStatsRepository repository;
    private AlienProductionStatsService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    public void setUp() {
        configSupplier = mock(ConfigSupplier.class);
        when(configSupplier.get()).thenReturn(ProductionStatsConfig.defaults());
        repository = mock(ProductionStatsRepository.class);
        when(repository.save(any())).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(null));
        when(repository.load(any())).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(null));
        service = new AlienProductionStatsService(configSupplier, repository);
    }

    private AlienSimulatorPlayer playerWithSlots(Map<Integer, FactorySlot> slots) {
        AlienSimulatorPlayer player = mock(AlienSimulatorPlayer.class);
        when(player.getId()).thenReturn(UUID.randomUUID());
        when(player.getFactorySlots()).thenReturn(slots);
        when(player.calculate(any(), eq(AlienStat.PRODUCTION_AMOUNT)))
                .thenAnswer(inv -> ((BigNumber) inv.getArgument(0)).copy());
        when(player.getStatValue(AlienStat.DOUBLE_CHANCE)).thenReturn(new BigNumber(0.5));
        return player;
    }

    private FactorySlot slotWith(int slotId, String worldId, double production) {
        Alien alien = mock(Alien.class);
        when(alien.getId()).thenReturn(UUID.randomUUID());
        when(alien.getName()).thenReturn("Zorg");
        when(alien.getTier()).thenReturn(2);
        when(alien.getProductionAmount()).thenReturn(new BigNumber(production));
        FactorySlot slot = mock(FactorySlot.class);
        when(slot.getSlotId()).thenReturn(slotId);
        when(slot.getWorldId()).thenReturn(worldId);
        when(slot.getAlien()).thenReturn(alien);
        return slot;
    }

    @Test
    public void slotStatsAppliesExpectedValueFormula() {
        AlienSimulatorPlayer player = playerWithSlots(new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0))));
        SlotProductionStats stats = service.getSlotStats(player, 7);
        assertEquals(150.0, stats.getPerSecond().toDouble(), 1e-9);
        assertEquals(9000.0, stats.getForPeriod(ProductionStatsConfig.defaults(), "per-minute").toDouble(), 1e-9);
    }

    @Test
    public void emptySlotYieldsZero() {
        FactorySlot empty = mock(FactorySlot.class);
        when(empty.getSlotId()).thenReturn(3);
        when(empty.getWorldId()).thenReturn("factory-1");
        when(empty.getAlien()).thenReturn(null);
        AlienSimulatorPlayer player = playerWithSlots(new HashMap<>(Map.of(3, empty)));
        assertEquals(0.0, service.getSlotStats(player, 3).getPerSecond().toDouble(), 1e-9);
    }

    @Test
    public void worldAndTotalAggregate() {
        Map<Integer, FactorySlot> slots = new HashMap<>();
        slots.put(1, slotWith(1, "factory-1", 100.0));
        slots.put(2, slotWith(2, "factory-1", 200.0));
        slots.put(3, slotWith(3, "factory-2", 400.0));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        when(player.getFactorySlots("factory-1")).thenReturn(
                java.util.Set.of(slots.get(1), slots.get(2)));
        assertEquals(450.0, service.getWorldStats(player, "factory-1").getPerSecond().toDouble(), 1e-9);
        assertEquals(1050.0, service.getTotalStats(player).getPerSecond().toDouble(), 1e-9);
    }

    @Test
    public void invalidateForcesRecompute() {
        Map<Integer, FactorySlot> slots = new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0)));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        assertEquals(150.0, service.getTotalStats(player).getPerSecond().toDouble(), 1e-9);
        slots.put(8, slotWith(8, "factory-1", 100.0));
        assertEquals(150.0, service.getTotalStats(player).getPerSecond().toDouble(), 1e-9);
        service.invalidate(player.getId());
        assertEquals(300.0, service.getTotalStats(player).getPerSecond().toDouble(), 1e-9);
    }
}
```

Note: `AlienSimulatorPlayer.getId()` — if the real getter is named differently (e.g. Lombok `@Data` on `SimulatorPlayer` with field `id`), adjust the mock to the real accessor; the service must use the same accessor. Check before implementing.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsServiceTest"`
Expected: FAIL (service does not exist).

- [ ] **Step 3: Write minimal implementation**

```java
package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class AlienProductionStatsService {

    private final ConfigSupplier<ProductionStatsConfig> config;
    private final ProductionStatsRepository repository;
    private final Map<UUID, PlayerStatsSnapshot> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Long> cacheTimestamps = new ConcurrentHashMap<>();

    public AlienProductionStatsService(ConfigSupplier<ProductionStatsConfig> config,
                                       ProductionStatsRepository repository) {
        this.config = config;
        this.repository = repository;
    }

    public SlotProductionStats getSlotStats(AlienSimulatorPlayer player, int slotId) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        return snapshot.getSlots().stream()
                .filter(slot -> slot.getSlotId() == slotId)
                .findFirst()
                .orElseGet(() -> new SlotProductionStats(slotId, "", null, "", 0, new BigNumber(0)));
    }

    public WorldProductionStats getWorldStats(AlienSimulatorPlayer player, String worldId) {
        BigNumber total = new BigNumber(0);
        for (FactorySlot slot : player.getFactorySlots(worldId)) {
            Alien alien = slot.getAlien();
            if (alien == null) continue;
            total.add(ProductionStatsCalculator.expectedPerSecond(player, alien));
        }
        return new WorldProductionStats(worldId, total);
    }

    public TotalProductionStats getTotalStats(AlienSimulatorPlayer player) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        BigNumber total = new BigNumber(0);
        for (SlotProductionStats slot : snapshot.getSlots()) {
            total.add(slot.getPerSecond().copy());
        }
        return new TotalProductionStats(total);
    }

    public void invalidate(UUID playerId) {
        cache.remove(playerId);
        cacheTimestamps.remove(playerId);
    }

    public CompletableFuture<Void> persist(AlienSimulatorPlayer player) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        return repository.save(snapshot);
    }

    public void persistDirty() {
        for (UUID playerId : List.copyOf(cache.keySet())) {
            PlayerStatsSnapshot snapshot = cache.get(playerId);
            if (snapshot != null) {
                repository.save(snapshot);
            }
        }
    }

    public CompletableFuture<Void> warmUp(AlienSimulatorPlayer player) {
        return repository.load(player.getId()).thenAccept(snapshot -> {
            if (snapshot != null && !snapshot.getSlots().isEmpty()) {
                cache.put(player.getId(), snapshot);
                cacheTimestamps.put(player.getId(), System.currentTimeMillis());
            }
        }).exceptionally(ex -> {
            log.warn("Failed to warm production stats cache. playerId={}", player.getId(), ex);
            return null;
        });
    }

    private PlayerStatsSnapshot snapshot(AlienSimulatorPlayer player) {
        long now = System.currentTimeMillis();
        long ttlMillis = config.get().getCacheTtlSeconds() * 1000L;
        PlayerStatsSnapshot cached = cache.get(player.getId());
        Long cachedAt = cacheTimestamps.get(player.getId());
        if (cached != null && cachedAt != null && (now - cachedAt) <= ttlMillis) {
            return cached;
        }
        List<SlotProductionStats> slots = new ArrayList<>();
        for (FactorySlot slot : player.getFactorySlots().values()) {
            Alien alien = slot.getAlien();
            if (alien == null) {
                slots.add(new SlotProductionStats(slot.getSlotId(), slot.getWorldId(),
                        null, "", 0, new BigNumber(0)));
                continue;
            }
            slots.add(new SlotProductionStats(slot.getSlotId(), slot.getWorldId(),
                    alien.getId(), alien.getName(), alien.getTier(),
                    ProductionStatsCalculator.expectedPerSecond(player, alien)));
        }
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(player.getId(), now, slots);
        cache.put(player.getId(), snapshot);
        cacheTimestamps.put(player.getId(), now);
        return snapshot;
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :plugin:test --tests "dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsServiceTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/alien/alien/stats/AlienProductionStatsService.java plugin/src/test/java/dev/matswuuu/simulator/alien/alien/stats/AlienProductionStatsServiceTest.java
git commit -m "feat: add alien production stats service with slot/world/total helpers"
```

### Task 6: Wiring (module, persist sweep, login/quit hooks)

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/alien/AlienSimulatorModule.java`
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/alien/player/AlienSimulatorPlayerInitializer.java`
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/alien/AlienSimulatorPlugin.java` (only if Jackson subtype registration is needed)
- Test: full build `./gradlew :plugin:build`

**Interfaces:**
- Consumes: `AlienProductionStatsService`, `ProductionStatsRepository`, `MongoModule.getC7xDatabase()` (keep the `MongoModule` instance passed to `registerModule` in a field), `ProductionStatsConfig` supplier (Task 1).

- [ ] **Step 1: Keep MongoModule reference and create beans**

In `AlienSimulatorPlugin.init()`, the `new MongoModule(...)` is currently anonymous. Change to keep a reference and pass its `getC7xDatabase()` into `AlienSimulatorModule`. Simplest approach honoring manual wiring: add a field + getter on the plugin, or construct `MongoModule` in a local variable first:

```java
MongoModule mongoModule = registerModule(new MongoModule(this, objectMapper, configModule.getMongoConfig()));
registerModule(new AlienSimulatorModule(this, objectMapper, configModule, mongoModule.getC7xDatabase()));
```

Check `SimulatorPlugin.registerModule` return type first — if it returns void, instead add a `getModule(Class)` lookup or store the `MongoModule` in a field before registering. Adapt to the real signature; do not invent API.

In `AlienSimulatorModule`: add constructor param `MongoDatabase c7xDatabase` (type `ru.cristalix.core.database.nosql.mongo.MongoDatabase`), new fields:

```java
private AlienProductionStatsService productionStatsService;
private ProductionStatsRepository productionStatsRepository;
```

In `registerBeans()`, right after `this.alienService = new AlienService(...)`:

```java
this.productionStatsRepository = new ProductionStatsRepository(
        c7xDatabase, objectMapper, configModule.getProductionStatsConfig());
this.productionStatsService = new AlienProductionStatsService(
        configModule.getProductionStatsConfig(), productionStatsRepository);
long intervalTicks = configModule.getProductionStatsConfig().get().getPersistIntervalSeconds() * 20L;
Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, productionStatsService::persistDirty, intervalTicks, intervalTicks);
```

Check `SimulatorModule` for the `objectMapper` field name (used above as `objectMapper`); mirror how other constructors in the module use it. If the field has another name, use that one.

- [ ] **Step 2: Add login warm-up + quit persist hooks**

In `AlienSimulatorPlayerInitializer`: accept `AlienProductionStatsService` via constructor (update the `new AlienSimulatorPlayerInitializer(...)` call in `getPlayerInitializer()` accordingly). Call `productionStatsService.warmUp(player)` in `initializeData()` next to `alienService.giveOfflineIncome(player)` (`AlienSimulatorPlayerInitializer.java:110`), and `productionStatsService.persist(player)` in `destroy()` next to UFO despawn (`:133`). Both return futures — do not block; attach `.exceptionally` logging only (the service already swallows/logs internally).

- [ ] **Step 3: Register Jackson subtypes only if needed**

The repository maps snapshots manually via `toJson/fromJson` (Task 4), so no `ObjectMapperModule` subtype registration is required. Verify by compiling; only touch `AlienSimulatorPlugin` if compilation or a runtime serialization error demands it.

- [ ] **Step 4: Run full build**

Run: `./gradlew :plugin:build`
Expected: BUILD SUCCESSFUL (includes all Task 1-5 tests + shadowJar). Note `compileJava.dependsOn("clean")` makes this slower than usual — allow it to finish.

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/alien/AlienSimulatorModule.java plugin/src/main/java/dev/matswuuu/simulator/alien/player/AlienSimulatorPlayerInitializer.java plugin/src/main/java/dev/matswuuu/simulator/alien/AlienSimulatorPlugin.java
git commit -m "feat: wire production stats service with mongo-backed persist sweep"
```

---

## Self-Review

- **Spec coverage:** configurable periods (Task 1 + expansion in Task 2) ✓; copy of real ethereum logic (Task 3, formula pinned by tests) ✓; per-slot store (Tasks 2/5 snapshot entries keyed by `getSlotId()`) ✓; world helper `getWorldStats` + total helper `getTotalStats` (Task 5) ✓; new Mongo collection via repository with collection name from config (Task 4) + wiring/persist sweep/login hooks (Task 6) ✓. Non-goals respected: no HUD/menu payload changes, no lottery-inversion fix, no per-tick writes.
- **Placeholder scan:** no TBD/TODO; every code step ships concrete code; Task 4/6 inspection notes name exact files and the fallback rule instead of deferring work.
- **Type consistency:** `SlotProductionStats(slotId, worldId, alienId, alienName, tier, perSecond)` matches across Tasks 2/4/5; `BigNumber.copy()/multiply(double)/add()` match real `BigNumber` API; `calculate`/`getStatValue` match `StatHolder`/`SimulatorPlayer`; config key `simulator.alien.production-stats` and collection `alien_production_stats` identical in spec and plan.
