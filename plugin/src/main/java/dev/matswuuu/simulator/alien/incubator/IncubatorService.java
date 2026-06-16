package dev.matswuuu.simulator.alien.incubator;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.util.TableUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import org.apache.commons.lang.ArrayUtils;
import org.bukkit.Location;

import java.util.*;

public class IncubatorService {

    private final Table<String, String, List<SlotData>> slots = HashBasedTable.create();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final ConfigSupplier<IncubatorConfig> incubatorConfig;

    public IncubatorService(VisualObjectService visualObjectService,
                            SimulatorWorldService worldService,
                            ConfigSupplier<IncubatorConfig> incubatorSlotConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.incubatorConfig = incubatorSlotConfig;
        init(incubatorSlotConfig.get());
    }

    private void init(IncubatorConfig incubatorConfig) {
        for (SimulatorWorld simulatorWorld : worldService.getWorlds()) {
            BaseWorld map = simulatorWorld.getMap();
            map.getPoints(IncubatorSlotDefinition.SPAWN_POINT).stream()
                    .sorted(
                            Comparator.<WorldPoint>comparingDouble(point -> point.getLocation().getX())
                                    .thenComparingDouble(point -> point.getLocation().getZ())
                    )
                    .forEach(this::addSlot);
        }
    }

    private Optional<IncubatorSlotDefinition> getSlotDefinition(String id) {
        return incubatorConfig.get().getSlots().stream()
                .filter(slotDefinition -> slotDefinition.getId().equals(id))
                .findFirst();
    }

    private void addSlot(WorldPoint point) {
        SimulatorWorld simulatorWorld = worldService.getWorld(point.getWorld())
                .orElseThrow(() -> new RuntimeException("World not found"));
        String worldId = simulatorWorld.getId();
        String[] tag = point.getTag().split(" ");

        String id = tag[0];
        if (getSlotDefinition(id).isEmpty()) {
            throw new IllegalStateException("Unknown slot id on %s:%s".formatted(worldId, point.getLocation().toVector()));
        }

        String[] coordinates = (String[]) ArrayUtils.subarray(tag, 1, tag.length);
        Location location = point.getAdjustedLocation(coordinates);
        TableUtils.listAdd(slots, worldId, id, new SlotData(id, worldId, location));
    }

    private List<IncubatorSlot> createPlayerSlots(Collection<SlotData> slots) {
        return slots.stream()
                .map(slotData -> {
                    String id = slotData.id();
                    String worldId = slotData.worldId();
                    int index = this.slots.get(worldId, id).indexOf(slotData);
                    return new IncubatorSlot(id, worldId, index);
                })
                .toList();
    }

    public void initializeInitialSlots(AlienSimulatorPlayer simulatorPlayer) {
        List<SlotData> initialSlots = new ArrayList<>();

        incubatorConfig.get().getInitialSlots().forEach((worldId, slotCounts) -> {
            slotCounts.forEach((slotId, count) -> {
                List<SlotData> availableSlots = slots.get(worldId, slotId);
                if (availableSlots == null) {
                    throw new IllegalStateException("No incubator slots found for %s:%s".formatted(worldId, slotId));
                }
                if (count < 0 || count > availableSlots.size()) {
                    throw new IllegalStateException(
                            "Invalid initial incubator slot count for %s:%s: %s, available: %s"
                                    .formatted(worldId, slotId, count, availableSlots.size())
                    );
                }

                for (int index = 0; index < count; index++) {
                    if (!hasPlayerSlot(simulatorPlayer, worldId, slotId, index)) {
                        initialSlots.add(availableSlots.get(index));
                    }
                }
            });
        });
        simulatorPlayer.getIncubatorSlots().addAll(createPlayerSlots(initialSlots));
    }

    private boolean hasPlayerSlot(AlienSimulatorPlayer simulatorPlayer,
                                  String worldId,
                                  String slotId,
                                  int index) {
        return simulatorPlayer.getIncubatorSlots().stream()
                .anyMatch(playerSlot ->
                        playerSlot.getWorldId().equals(worldId)
                                && playerSlot.getId().equals(slotId)
                                && playerSlot.getIndex() == index
                );
    }

    public void initializeSlots(AlienSimulatorPlayer simulatorPlayer,
                                Collection<IncubatorSlot> playerSlots) {
        Set<IncubatorSlotModel> models = new HashSet<>();
        for (IncubatorSlot playerSlot : playerSlots) {
            IncubatorSlotDefinition slotDefinition = getSlotDefinition(playerSlot.getId())
                    .orElseThrow(() -> new IllegalStateException("Incubator slot definition not found"));
            SlotData slotData = slots.get(playerSlot.getWorldId(), playerSlot.getId()).get(playerSlot.getIndex());
            Location location = slotData.location();

            IncubatorSlotModel incubatorSlot = new IncubatorSlotModel(location);
            incubatorSlot.setWhoCanView(Set.of(simulatorPlayer.getId()));
            incubatorSlot.setLocationAndRotation(location);
            incubatorSlot.setModelDisplay(slotDefinition.getModelDisplay());
            models.add(incubatorSlot);
        }

        visualObjectService.addVisualObjects(models);
//
//        if (!playerSlot.isFree()) {
//            initializeEgg();
//        }
    }

    private void initializeEgg() {

    }

    public boolean placeEgg(AlienSimulatorPlayer simulatorPlayer, GameEgg egg) {
        String worldId = simulatorPlayer.getCurrentWorld().getId();
        IncubatorSlot freeSlot = simulatorPlayer.getIncubatorSlots().stream()
                .filter(IncubatorSlot::isFree)
                .filter(incubatorSlot -> incubatorSlot.getWorldId().equals(worldId))
                .findFirst()
                .orElse(null);
        if (freeSlot == null) {
            return false;
        }

        freeSlot.setEgg(egg);
        freeSlot.setStartTime(System.currentTimeMillis());
        initializeEgg();

        return true;
    }

    private record SlotData(String id, String worldId, Location location) {

    }

}
