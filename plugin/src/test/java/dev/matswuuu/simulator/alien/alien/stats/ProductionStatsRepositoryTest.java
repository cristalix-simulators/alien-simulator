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

    @Test
    public void emptySlotWithNullAlienIdRoundTrips() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        UUID playerId = UUID.randomUUID();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(playerId, 456L, List.of(
                new SlotProductionStats(3, "factory-1", null, "", 0, new BigNumber(0)),
                new SlotProductionStats(7, "factory-1", UUID.randomUUID(), "Zorg", 3, new BigNumber(150))));
        ObjectNode json = ProductionStatsRepository.toJson(mapper, snapshot);
        assertTrue(json.get("slots").get(0).get("alienId").isNull());
        PlayerStatsSnapshot restored = ProductionStatsRepository.fromJson(mapper, json);
        assertEquals(playerId, restored.getPlayerId());
        assertEquals(2, restored.getSlots().size());
        assertNull(restored.getSlots().get(0).getAlienId());
        assertEquals(0.0, restored.getSlots().get(0).getPerSecond().toDouble(), 1e-9);
        assertNotNull(restored.getSlots().get(1).getAlienId());
    }

    @Test
    public void malformedSlotIsSkipped() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        UUID playerId = UUID.randomUUID();
        ObjectNode root = mapper.createObjectNode();
        root.put("playerId", playerId.toString());
        root.put("updatedAt", 789L);
        var slots = root.putArray("slots");
        ObjectNode good = slots.addObject();
        good.put("slotId", 7);
        good.put("worldId", "factory-1");
        good.put("alienId", UUID.randomUUID().toString());
        good.put("alienName", "Zorg");
        good.put("tier", 3);
        ObjectNode perSecond = good.putObject("perSecond");
        perSecond.put("mantissa", 1.5);
        perSecond.put("exponent", 2L);
        ObjectNode bad = slots.addObject();
        bad.put("slotId", 9);
        bad.put("worldId", "factory-1");
        bad.putNull("alienId");
        bad.put("alienName", "Xen");
        bad.put("tier", 1);
        PlayerStatsSnapshot restored = ProductionStatsRepository.fromJson(mapper, root);
        assertEquals(playerId, restored.getPlayerId());
        assertEquals(1, restored.getSlots().size());
        assertEquals(7, restored.getSlots().get(0).getSlotId());
    }
}
