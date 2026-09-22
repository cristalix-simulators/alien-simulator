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
    private StubRepository repository;
    private AlienProductionStatsService service;

    // Mockito cannot mock ProductionStatsRepository: loading it requires
    // CoreAPI's MongoDatabase, which is provided-scope, and the CoreAPI jar
    // shades stale jackson-annotations that break databind on the test classpath.
    private static class StubRepository extends ProductionStatsRepository {
        private int saveCount;

        StubRepository(ConfigSupplier<ProductionStatsConfig> config) {
            super(null, null, config, Runnable::run);
        }

        @Override
        public java.util.concurrent.CompletableFuture<Void> save(PlayerStatsSnapshot snapshot) {
            saveCount++;
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        }

        @Override
        public java.util.concurrent.CompletableFuture<PlayerStatsSnapshot> load(UUID playerId) {
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        }

        int getSaveCount() {
            return saveCount;
        }
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    public void setUp() {
        configSupplier = mock(ConfigSupplier.class);
        when(configSupplier.get()).thenReturn(ProductionStatsConfig.defaults());
        repository = new StubRepository(configSupplier);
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
        assertEquals(9000.0, stats.getForPeriod(java.time.Duration.ofMinutes(1)).toDouble(), 1e-9);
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

    @Test
    public void worldStatsEqualSliceOfTotalWithinTtl() {
        Map<Integer, FactorySlot> slots = new HashMap<>();
        slots.put(1, slotWith(1, "factory-1", 100.0));
        slots.put(2, slotWith(2, "factory-1", 200.0));
        slots.put(3, slotWith(3, "factory-2", 400.0));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        double worldOne = service.getWorldStats(player, "factory-1").getPerSecond().toDouble();
        double worldTwo = service.getWorldStats(player, "factory-2").getPerSecond().toDouble();
        double total = service.getTotalStats(player).getPerSecond().toDouble();
        assertEquals(450.0, worldOne, 1e-9);
        assertEquals(600.0, worldTwo, 1e-9);
        assertEquals(total, worldOne + worldTwo, 1e-9);
    }

    @Test
    public void mutatingSlotStatsResultDoesNotCorruptCache() {
        AlienSimulatorPlayer player = playerWithSlots(new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0))));
        SlotProductionStats stats = service.getSlotStats(player, 7);
        stats.getPerSecond().multiply(999.0);
        assertEquals(150.0, service.getTotalStats(player).getPerSecond().toDouble(), 1e-9);
    }

    @Test
    public void slotTrendTracksImprovementAndWorsening() {
        Map<Integer, FactorySlot> slots = new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0)));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        assertEquals(0, service.getSlotTrend(player, 7));

        when(slots.get(7).getAlien().getProductionAmount()).thenReturn(new BigNumber(200.0));
        service.invalidate(player.getId());
        assertEquals(1, service.getSlotTrend(player, 7));

        when(slots.get(7).getAlien().getProductionAmount()).thenReturn(new BigNumber(50.0));
        service.invalidate(player.getId());
        assertEquals(-1, service.getSlotTrend(player, 7));

        service.invalidate(player.getId());
        assertEquals(0, service.getSlotTrend(player, 7));
    }

    @Test
    public void addedSlotCountsAsImprovementAndRemovedAsWorsening() {
        Map<Integer, FactorySlot> slots = new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0)));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        assertEquals(0, service.getSlotTrend(player, 7));

        slots.put(8, slotWith(8, "factory-1", 100.0));
        service.invalidate(player.getId());
        assertEquals(1, service.getSlotTrend(player, 8));
        assertEquals(0, service.getSlotTrend(player, 7));

        slots.remove(8);
        service.invalidate(player.getId());
        assertEquals(-1, service.getSlotTrend(player, 8));
    }

    @Test
    public void worldTrendFollowsWorldTotal() {
        Map<Integer, FactorySlot> slots = new HashMap<>();
        slots.put(1, slotWith(1, "factory-1", 100.0));
        slots.put(2, slotWith(2, "factory-2", 100.0));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        assertEquals(0, service.getWorldTrend(player, "factory-1"));

        when(slots.get(1).getAlien().getProductionAmount()).thenReturn(new BigNumber(200.0));
        service.invalidate(player.getId());
        assertEquals(1, service.getWorldTrend(player, "factory-1"));
        assertEquals(0, service.getWorldTrend(player, "factory-2"));
    }

    @Test
    public void trendResetsAfterEvict() {
        Map<Integer, FactorySlot> slots = new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0)));
        AlienSimulatorPlayer player = playerWithSlots(slots);
        assertEquals(0, service.getSlotTrend(player, 7));

        when(slots.get(7).getAlien().getProductionAmount()).thenReturn(new BigNumber(200.0));
        service.invalidate(player.getId());
        assertEquals(1, service.getSlotTrend(player, 7));

        service.evict(player.getId());
        assertEquals(0, service.getSlotTrend(player, 7));
        assertEquals(0, service.getWorldTrend(player, "factory-1"));
    }

    @Test
    public void persistDirtySavesOnceUntilNextChange() {
        AlienSimulatorPlayer player = playerWithSlots(new HashMap<>(Map.of(7, slotWith(7, "factory-1", 100.0))));
        service.getTotalStats(player);
        service.persistDirty();
        assertEquals(1, repository.getSaveCount());
        service.persistDirty();
        assertEquals(1, repository.getSaveCount());
    }
}
