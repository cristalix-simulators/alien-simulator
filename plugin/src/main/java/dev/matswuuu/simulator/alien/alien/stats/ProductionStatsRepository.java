package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.config.ConfigSupplier;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;
import tools.jackson.databind.ObjectMapper;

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
                PlayerStatsDocument doc = PlayerStatsDocument.from(snapshot);
                var document = database.createDocument().fromJson(objectMapper.writeValueAsString(doc));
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
                return PlayerStatsDocument.readLenient(objectMapper, found.toJson());
            } catch (Exception ex) {
                log.warn("Failed to load production stats. playerId={}", playerId, ex);
                return new PlayerStatsSnapshot(playerId, 0L, List.of());
            }
        }, MONGO_IO);
    }
}
