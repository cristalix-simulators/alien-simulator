package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.BigNumberDocument;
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
            if (snapshot == null) {
                log.warn("Refused to persist null production stats snapshot");
                return;
            }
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
                var found = database.findFirst(config.get().getMongoCollection(), query).join();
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
