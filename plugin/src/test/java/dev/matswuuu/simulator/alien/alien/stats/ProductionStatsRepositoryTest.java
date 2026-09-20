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
        assertEquals(snapshot.getUpdatedAt(), restored.getUpdatedAt());
        assertEquals(150.0, restored.getSlots().get(0).getPerSecond().toDouble(), 1e-9);
        assertEquals("factory-1", restored.getSlots().get(1).getWorldId());
    }

    @Test
    public void emptySnapshotRoundTrips() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), 0L, List.of());
        PlayerStatsSnapshot restored = ProductionStatsRepository.fromJson(mapper,
                ProductionStatsRepository.toJson(mapper, snapshot));
        assertEquals(snapshot.getUpdatedAt(), restored.getUpdatedAt());
        assertTrue(restored.getSlots().isEmpty());
    }
}
