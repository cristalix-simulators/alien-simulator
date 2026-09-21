package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

public class StatsDtoTest {

    @Test
    public void forPeriodAcceptsArbitraryDuration() {
        SlotProductionStats stats = new SlotProductionStats(1, "w", UUID.randomUUID(), "Z", 1, new BigNumber(5));
        assertEquals(450.0, stats.getForPeriod(Duration.ofSeconds(90)).toDouble(), 1e-9);
        assertEquals(5.0, stats.getPerSecond().toDouble(), 1e-9);
    }

    @Test
    public void forPeriodRejectsNull() {
        SlotProductionStats stats = new SlotProductionStats(1, "w", UUID.randomUUID(), "Z", 1, new BigNumber(5));
        assertThrows(NullPointerException.class, () -> stats.getForPeriod(null));
    }

    @Test
    public void worldAndTotalCarrySums() {
        WorldProductionStats world = new WorldProductionStats("factory-1", new BigNumber(30));
        assertEquals(30.0, world.getPerSecond().toDouble(), 1e-9);
        assertEquals(1800.0, world.getForPeriod(Duration.ofMinutes(1)).toDouble(), 1e-9);
        TotalProductionStats total = new TotalProductionStats(new BigNumber(50));
        assertEquals(50.0, total.getPerSecond().toDouble(), 1e-9);
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), System.currentTimeMillis(), List.of());
        assertTrue(snapshot.getSlots().isEmpty());
    }
}
