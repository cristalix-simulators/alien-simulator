package dev.matswuuu.simulator.alien.incubator;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.game.PlayerService;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.util.TableUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.ArrayUtils;
import org.bukkit.Location;

import java.util.*;

@Slf4j
public class IncubatorService {

    private final Table<String, String, List<SlotData>> slots = HashBasedTable.create();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final PlayerService playerService;
    private final AlienService alienService;
    private final ConfigSupplier<IncubatorConfig> incubatorConfig;

    public IncubatorService(VisualObjectService visualObjectService,
                            SimulatorWorldService worldService,
                            GameObjectService gameObjectService,
                            PlayerService playerService,
                            AlienService alienService,
                            ConfigSupplier<IncubatorConfig> incubatorSlotConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.alienService = alienService;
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

    public void initializeInitialSlots(AlienSimulatorPlayer simulatorPlayer) {
        List<IncubatorSlot> initialSlots = new ArrayList<>();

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
                        initialSlots.add(new IncubatorSlot(slotId, worldId, index));
                    }
                }
            });
        });
        simulatorPlayer.getIncubatorSlots().addAll(initialSlots);
    }

    public void normalizeSlots(Collection<IncubatorSlot> incubatorSlots) {
        for (IncubatorSlot incubatorSlot : incubatorSlots) {
            SimulatorWorld simulatorWorld = worldService.getWorld(incubatorSlot.getWorldId())
                    .orElseThrow(() -> new RuntimeException("World not found"));
            incubatorSlot.setDisplayName(simulatorWorld.getDisplayName() + ", Слот #" + (incubatorSlot.getIndex() + 1));

            if (incubatorSlot.getEgg() != null) {
                gameObjectService.normalize(incubatorSlot.getEgg());
            }
            if (incubatorSlot.getAlien() != null) {
                gameObjectService.normalize(incubatorSlot.getAlien());
            }
        }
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
        Set<IncubatorSlotModel> addModels = new HashSet<>();
        Set<IncubatorSlotModel> updateModels = new HashSet<>();
        for (IncubatorSlot playerSlot : playerSlots) {
            IncubatorSlotDefinition slotDefinition = getSlotDefinition(playerSlot.getId())
                    .orElseThrow(() -> new IllegalStateException("Incubator slot definition not found"));
            SlotData slotData = slots.get(playerSlot.getWorldId(), playerSlot.getId()).get(playerSlot.getIndex());
            Location location = slotData.location();

            IncubatorSlotModel model = playerSlot.getCurrentModel();
            if (model == null) {
                model = new IncubatorSlotModel(location);
                playerSlot.setCurrentModel(model);
                addModels.add(model);
            } else {
                updateModels.add(model);
            }
            model.setWhoCanView(Set.of(simulatorPlayer.getId()));
            model.setLocationAndRotation(location);
            model.setModelDisplay(slotDefinition.getModelDisplay());
            model.setSlotId(playerSlot.getSlotId());
            if (playerSlot.getEgg() != null) {
                GameEgg egg = playerSlot.getEgg();
                model.setOccupantModelDisplay(egg.getModelDisplay());
                model.setTimer(egg.getGrowStartTime(), egg.getGrowEndTime());
            } else if (playerSlot.getAlien() != null) {
                model.setOccupantModelDisplay(playerSlot.getAlien().getModelDisplay());
                model.setTimer(0, 0);
            } else {
                model.setOccupantModelDisplay(null);
                model.setTimer(0, 0);
            }
        }

        visualObjectService.addVisualObjects(addModels);
        visualObjectService.updateVisualObjects(updateModels);
    }

    public void placeEgg(AlienSimulatorPlayer simulatorPlayer,
                         GameEgg egg,
                         IncubatorSlot incubatorSlot) {
        if (incubatorSlot.getEgg() != null) {
            throw new IllegalStateException("Slot is already occupied");
        }

        simulatorPlayer.getInventory().removeItem(egg);
        incubatorSlot.setEgg(egg);
        egg.setGrowStartTime(System.currentTimeMillis());
        initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
        log.info("Placed egg in incubator slot. playerId={}, incubatorSlot={}, eggId={}",
                simulatorPlayer.getId(), incubatorSlot.getSlotId(), egg.getId());
    }

    public void placeAlien(AlienSimulatorPlayer simulatorPlayer,
                           Alien alien,
                           IncubatorSlot incubatorSlot) {
        if (incubatorSlot.getAlien() != null) {
            throw new IllegalStateException("Slot is already occupied");
        }

        simulatorPlayer.getInventory().removeItem(alien);
        incubatorSlot.setAlien(alien);
        initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
        log.info("Placed alien in incubator slot. playerId={}, incubatorSlot={}, alienId={}",
                simulatorPlayer.getId(), incubatorSlot.getSlotId(), alien.getId());
    }

    public void removeOccupant(AlienSimulatorPlayer simulatorPlayer,
                               IncubatorSlot incubatorSlot) {
        GameEgg egg = incubatorSlot.getEgg();
        if (egg != null) {
            if (playerService.addItem(simulatorPlayer, egg)) {
                egg.setGrowStartTime(0);
                incubatorSlot.setEgg(null);
                initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
            }
            return;
        }

        Alien alien = incubatorSlot.getAlien();
        if (alien != null) {
            if (alienService.addAlien(simulatorPlayer, alien)) {
                incubatorSlot.setAlien(null);
                initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
            }
        }
    }

    private record SlotData(String id, String worldId, Location location) {

    }

}
