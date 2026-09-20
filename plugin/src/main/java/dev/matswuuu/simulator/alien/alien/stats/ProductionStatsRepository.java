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
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class ProductionStatsRepository {

    private static final Executor MONGO_IO = Executors.newFixedThreadPool(4, new java.util.concurrent.ThreadFactory() {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "production-stats-mongo-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    });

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
        }, MONGO_IO);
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
        }, MONGO_IO);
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
            if (slot.getAlienId() == null) {
                node.putNull("alienId");
            } else {
                node.put("alienId", slot.getAlienId().toString());
            }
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
        if (root == null || !root.hasNonNull("playerId")) {
            throw new IllegalArgumentException(
                    "Production stats document is missing required 'playerId' field: " + root);
        }
        UUID playerId = UUID.fromString(root.get("playerId").asText());
        long updatedAt = root.hasNonNull("updatedAt") ? root.get("updatedAt").asLong(0L) : 0L;
        List<SlotProductionStats> slots = new ArrayList<>();
        int index = -1;
        for (var node : root.withArray("slots")) {
            index++;
            try {
                if (!node.hasNonNull("slotId") || !node.hasNonNull("worldId") || !node.has("alienId")
                        || !node.hasNonNull("perSecond") || !node.get("perSecond").hasNonNull("mantissa")
                        || !node.get("perSecond").hasNonNull("exponent")) {
                    log.warn("Skipping malformed production stats slot at index {} for playerId={}", index, playerId);
                    continue;
                }
                UUID alienId = node.get("alienId").isNull()
                        ? null
                        : UUID.fromString(node.get("alienId").asText());
                BigNumberDocument bn = new BigNumberDocument();
                bn.setMantissa(node.get("perSecond").get("mantissa").asDouble());
                bn.setExponent(node.get("perSecond").get("exponent").asLong());
                slots.add(new SlotProductionStats(
                        node.get("slotId").asInt(),
                        node.get("worldId").asText(),
                        alienId,
                        node.hasNonNull("alienName") ? node.get("alienName").asText() : "",
                        node.hasNonNull("tier") ? node.get("tier").asInt() : 0,
                        BigNumberDocument.to(bn)));
            } catch (Exception ex) {
                log.warn("Skipping malformed production stats slot at index {} for playerId={}", index, playerId, ex);
            }
        }
        return new PlayerStatsSnapshot(playerId, updatedAt, slots);
    }
}
