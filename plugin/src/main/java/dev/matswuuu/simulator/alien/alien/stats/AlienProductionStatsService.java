package dev.matswuuu.simulator.alien.alien.stats;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienCalculator;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
public class AlienProductionStatsService {

    private final ConfigSupplier<ProductionStatsConfig> config;
    private final ProductionStatsRepository repository;
    private final Cache<UUID, PlayerStatsSnapshot> cache;
    private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();
    // Baselines for trend comparison: the snapshot served before the current one.
    // Updated on every recompute, so invalidate() + recompute reports the
    // pre-mutation production as the baseline. Evicted on player quit.
    private final ConcurrentHashMap<UUID, PlayerStatsSnapshot> lastSeen = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, PlayerStatsSnapshot> previous = new ConcurrentHashMap<>();

    public AlienProductionStatsService(ConfigSupplier<ProductionStatsConfig> config,
                                       ProductionStatsRepository repository) {
        this.config = config;
        this.repository = repository;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(config.get().getCacheTtlSeconds(), TimeUnit.SECONDS)
                .build();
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
        cache.invalidate(playerId);
        dirty.add(playerId);
    }

    /**
     * Compares current per-second production against the previously computed
     * snapshot: 1 = improved, -1 = worsened, 0 = same or no baseline yet.
     */
    public int getSlotTrend(AlienSimulatorPlayer player, int slotId) {
        PlayerStatsSnapshot current = snapshot(player);
        PlayerStatsSnapshot prev = previous.get(player.getId());
        if (prev == null) {
            return 0;
        }
        return Integer.signum(slotPerSecond(current, slotId).compareTo(slotPerSecond(prev, slotId)));
    }

    /**
     * Compares current per-second world total against the previously computed
     * snapshot: 1 = improved, -1 = worsened, 0 = same or no baseline yet.
     */
    public int getWorldTrend(AlienSimulatorPlayer player, String worldId) {
        PlayerStatsSnapshot current = snapshot(player);
        PlayerStatsSnapshot prev = previous.get(player.getId());
        if (prev == null) {
            return 0;
        }
        return Integer.signum(worldPerSecond(current, worldId).compareTo(worldPerSecond(prev, worldId)));
    }

    /** Drops cached state for a player, e.g. on quit. */
    public void evict(UUID playerId) {
        cache.invalidate(playerId);
        lastSeen.remove(playerId);
        previous.remove(playerId);
        dirty.remove(playerId);
    }

    public CompletableFuture<Void> persist(AlienSimulatorPlayer player) {
        PlayerStatsSnapshot snapshot = snapshot(player);
        return repository.save(snapshot);
    }

    public void persistDirty() {
        for (UUID playerId : List.copyOf(dirty)) {
            try {
                PlayerStatsSnapshot snapshot = cache.getIfPresent(playerId);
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
                lastSeen.put(player.getId(), snapshot);
            }
        }).exceptionally(ex -> {
            log.warn("Failed to warm production stats cache. playerId={}", player.getId(), ex);
            return null;
        });
    }

    private PlayerStatsSnapshot snapshot(AlienSimulatorPlayer player) {
        PlayerStatsSnapshot cached = cache.getIfPresent(player.getId());
        if (cached != null) {
            return cached;
        }
        PlayerStatsSnapshot last = lastSeen.get(player.getId());
        if (last != null) {
            previous.put(player.getId(), last);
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
                    AlienCalculator.calculateProductionPerSecond(player, alien)));
        }
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(player.getId(), System.currentTimeMillis(), slots);
        cache.put(player.getId(), snapshot);
        lastSeen.put(player.getId(), snapshot);
        dirty.add(player.getId());
        return snapshot;
    }

    private static BigNumber slotPerSecond(PlayerStatsSnapshot snapshot, int slotId) {
        return snapshot.getSlots().stream()
                .filter(slot -> slot.getSlotId() == slotId)
                .findFirst()
                .map(slot -> slot.getPerSecond().copy())
                .orElseGet(() -> new BigNumber(0));
    }

    private static BigNumber worldPerSecond(PlayerStatsSnapshot snapshot, String worldId) {
        return snapshot.getSlots().stream()
                .filter(slot -> worldId.equals(slot.getWorldId()))
                .map(slot -> slot.getPerSecond().copy())
                .reduce(new BigNumber(0), BigNumber::add);
    }
}
