package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class AlienProductionStatsService {

    private final ConfigSupplier<ProductionStatsConfig> config;
    private final ProductionStatsRepository repository;
    private final Map<UUID, PlayerStatsSnapshot> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Long> cacheTimestamps = new ConcurrentHashMap<>();
    private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();

    public AlienProductionStatsService(ConfigSupplier<ProductionStatsConfig> config,
                                       ProductionStatsRepository repository) {
        this.config = config;
        this.repository = repository;
    }

    public SlotProductionStats getSlotStats(AlienSimulatorPlayer player, int slotId) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        return snapshot.getSlots().stream()
                .filter(slot -> slot.getSlotId() == slotId)
                .findFirst()
                .map(slot -> new SlotProductionStats(slot.getSlotId(), slot.getWorldId(),
                        slot.getAlienId(), slot.getAlienName(), slot.getTier(),
                        slot.getPerSecond().copy()))
                .orElseGet(() -> new SlotProductionStats(slotId, "", null, "", 0, new BigNumber(0)));
    }

    public WorldProductionStats getWorldStats(AlienSimulatorPlayer player, String worldId) {
        BigNumber total = snapshot(player).getSlots().stream()
                .filter(slot -> worldId.equals(slot.getWorldId()))
                .map(slot -> slot.getPerSecond().copy())
                .reduce(new BigNumber(0), BigNumber::add);
        return new WorldProductionStats(worldId, total);
    }

    public TotalProductionStats getTotalStats(AlienSimulatorPlayer player) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        BigNumber total = new BigNumber(0);
        for (SlotProductionStats slot : snapshot.getSlots()) {
            total.add(slot.getPerSecond().copy());
        }
        return new TotalProductionStats(total);
    }

    public void invalidate(UUID playerId) {
        cache.remove(playerId);
        cacheTimestamps.remove(playerId);
        dirty.add(playerId);
    }

    public CompletableFuture<Void> persist(AlienSimulatorPlayer player) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        return repository.save(snapshot);
    }

    public void persistDirty() {
        for (UUID playerId : List.copyOf(dirty)) {
            try {
                PlayerStatsSnapshot snapshot = cache.get(playerId);
                if (snapshot == null) {
                    dirty.remove(playerId);
                    continue;
                }
                repository.save(snapshot).whenComplete((ignored, error) -> {
                    if (error != null) {
                        log.warn("Failed to persist dirty production stats. playerId={}", playerId, error);
                    } else {
                        dirty.remove(playerId);
                    }
                });
            } catch (Exception ex) {
                log.warn("Failed to persist dirty production stats. playerId={}", playerId, ex);
            }
        }
    }

    public CompletableFuture<Void> warmUp(AlienSimulatorPlayer player) {
        return repository.load(player.getId()).thenAccept(snapshot -> {
            if (snapshot != null && !snapshot.getSlots().isEmpty()) {
                cache.put(player.getId(), snapshot);
                cacheTimestamps.put(player.getId(), System.currentTimeMillis());
            }
        }).exceptionally(ex -> {
            log.warn("Failed to warm production stats cache. playerId={}", player.getId(), ex);
            return null;
        });
    }

    private PlayerStatsSnapshot snapshot(AlienSimulatorPlayer player) {
        long now = System.currentTimeMillis();
        long ttlMillis = config.get().getCacheTtlSeconds() * 1000L;
        PlayerStatsSnapshot cached = cache.get(player.getId());
        Long cachedAt = cacheTimestamps.get(player.getId());
        if (cached != null && cachedAt != null && (now - cachedAt) <= ttlMillis) {
            return cached;
        }
        List<SlotProductionStats> slots = new ArrayList<>();
        for (FactorySlot slot : player.getFactorySlots().values()) {
            Alien alien = slot.getAlien();
            if (alien == null) {
                slots.add(new SlotProductionStats(slot.getSlotId(), slot.getWorldId(),
                        null, "", 0, new BigNumber(0)));
                continue;
            }
            slots.add(new SlotProductionStats(slot.getSlotId(), slot.getWorldId(),
                    alien.getId(), alien.getName(), alien.getTier(),
                    ProductionStatsCalculator.expectedPerSecond(player, alien)));
        }
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(player.getId(), now, slots);
        cache.put(player.getId(), snapshot);
        cacheTimestamps.put(player.getId(), now);
        dirty.add(player.getId());
        return snapshot;
    }
}
