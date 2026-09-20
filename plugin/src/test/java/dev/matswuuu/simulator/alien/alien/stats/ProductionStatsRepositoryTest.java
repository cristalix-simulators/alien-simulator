package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.UUID;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

public class ProductionStatsRepositoryTest {

    private PlayerStatsSnapshot roundTrip(ObjectMapper mapper, PlayerStatsSnapshot snapshot) throws Exception {
        String json = mapper.writeValueAsString(PlayerStatsDocument.from(snapshot));
        return PlayerStatsDocument.readLenient(mapper, json);
    }

    @Test
    public void snapshotSerializesPerSlotBigNumbers() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), 123L, List.of(
                new SlotProductionStats(7, "factory-1", UUID.randomUUID(), "Zorg", 3, new BigNumber(150)),
                new SlotProductionStats(9, "factory-1", UUID.randomUUID(), "Xen", 1, new BigNumber(25))));
        PlayerStatsSnapshot restored = roundTrip(mapper, snapshot);
        assertEquals(snapshot.getPlayerId(), restored.getPlayerId());
        assertEquals(snapshot.getUpdatedAt(), restored.getUpdatedAt());
        assertEquals(2, restored.getSlots().size());
        assertEquals(7, restored.getSlots().get(0).getSlotId());
        assertEquals(150.0, restored.getSlots().get(0).getPerSecond().toDouble(), 1e-9);
        assertEquals("factory-1", restored.getSlots().get(1).getWorldId());
        assertEquals("Zorg", restored.getSlots().get(0).getAlienName());
        assertEquals(3, restored.getSlots().get(0).getTier());
    }

    @Test
    public void strictDatabindRoundTrip() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), 321L, List.of(
                new SlotProductionStats(5, "factory-2", UUID.randomUUID(), "Xen", 2, new BigNumber(42))));
        String json = mapper.writeValueAsString(PlayerStatsDocument.from(snapshot));
        PlayerStatsSnapshot restored = mapper.readValue(json, PlayerStatsDocument.class).toSnapshot();
        assertEquals(snapshot.getPlayerId(), restored.getPlayerId());
        assertEquals(snapshot.getUpdatedAt(), restored.getUpdatedAt());
        assertEquals(1, restored.getSlots().size());
        assertEquals(42.0, restored.getSlots().get(0).getPerSecond().toDouble(), 1e-9);
    }

    @Test
    public void emptySnapshotRoundTrips() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(UUID.randomUUID(), 0L, List.of());
        PlayerStatsSnapshot restored = roundTrip(mapper, snapshot);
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
        PlayerStatsSnapshot restored = roundTrip(mapper, snapshot);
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
        UUID alienId = UUID.randomUUID();
        String json = """
                {"playerId":"%s","updatedAt":789,"slots":[
                {"slotId":7,"worldId":"factory-1","alienId":"%s","alienName":"Zorg","tier":3,
                 "perSecond":{"mantissa":1.5,"exponent":2}},
                {"slotId":9,"worldId":"factory-1","alienId":null,"alienName":"Xen","tier":1}
                ]}""".formatted(playerId, alienId);
        PlayerStatsSnapshot restored = PlayerStatsDocument.readLenient(mapper, json);
        assertEquals(playerId, restored.getPlayerId());
        assertEquals(789L, restored.getUpdatedAt());
        assertEquals(1, restored.getSlots().size());
        assertEquals(7, restored.getSlots().get(0).getSlotId());
    }

    @Test
    public void missingPlayerIdThrows() {
        ObjectMapper mapper = new ObjectMapper();
        assertThrows(IllegalArgumentException.class,
                () -> PlayerStatsDocument.readLenient(mapper, "{\"updatedAt\":1,\"slots\":[]}"));
    }
}
