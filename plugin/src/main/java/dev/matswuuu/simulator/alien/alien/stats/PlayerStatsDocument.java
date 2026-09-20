package dev.matswuuu.simulator.alien.alien.stats;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Slf4j
public class PlayerStatsDocument {

    private UUID playerId;
    private long updatedAt;
    private List<SlotStatsDocument> slots = new ArrayList<>();

    public static PlayerStatsDocument from(PlayerStatsSnapshot snapshot) {
        List<SlotStatsDocument> slots = new ArrayList<>();
        for (SlotProductionStats stats : snapshot.getSlots()) {
            slots.add(SlotStatsDocument.from(stats));
        }
        return new PlayerStatsDocument(snapshot.getPlayerId(), snapshot.getUpdatedAt(), slots);
    }

    public PlayerStatsSnapshot toSnapshot() {
        if (playerId == null) {
            throw new IllegalArgumentException("Production stats document is missing required 'playerId' field");
        }
        List<SlotProductionStats> stats = new ArrayList<>();
        if (slots != null) {
            for (SlotStatsDocument slot : slots) {
                stats.add(slot.toStats());
            }
        }
        return new PlayerStatsSnapshot(playerId, updatedAt, stats);
    }

    public static PlayerStatsSnapshot readLenient(ObjectMapper mapper, String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        JsonNode idNode = root.get("playerId");
        if (idNode == null || idNode.isNull()) {
            throw new IllegalArgumentException(
                    "Production stats document is missing required 'playerId' field: " + json);
        }
        UUID playerId = UUID.fromString(idNode.asText());
        long updatedAt = root.hasNonNull("updatedAt") ? root.get("updatedAt").asLong(0L) : 0L;
        List<SlotProductionStats> stats = new ArrayList<>();
        JsonNode array = root.get("slots");
        if (array != null && array.isArray()) {
            int index = -1;
            for (JsonNode node : array) {
                index++;
                try {
                    stats.add(mapper.treeToValue(node, SlotStatsDocument.class).toStats());
                } catch (Exception ex) {
                    log.warn("Skipping malformed production stats slot at index {} for playerId={}",
                            index, playerId);
                }
            }
        }
        return new PlayerStatsSnapshot(playerId, updatedAt, stats);
    }
}
