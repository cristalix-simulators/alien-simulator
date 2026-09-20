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
