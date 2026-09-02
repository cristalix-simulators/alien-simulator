package dev.matswuuu.simulator.alien.incubator;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.util.NumberUtils;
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
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class IncubatorService {

    private final Table<String, String, List<SlotData>> slots = HashBasedTable.create();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;
    private final AlienService alienService;
    private final ConfigSupplier<IncubatorConfig> incubatorConfig;

    public IncubatorService(VisualObjectService visualObjectService,
                            SimulatorWorldService worldService,
                            GameObjectService gameObjectService,
                            AlienSimulatorPlayerService playerService,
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

    public Optional<IncubatorSlotDefinition> getSlotDefinition(String id) {
        return incubatorConfig.get().getSlots().stream()
                .filter(slotDefinition -> slotDefinition.getId().equals(id))
                .findFirst();
    }

    private void addSlot(WorldPoint point) {
        SimulatorWorld simulatorWorld = worldService.requireWorld(point.getWorld());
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
        incubatorConfig.get().getInitialSlots().forEach((worldId, slotCounts) -> {
            slotCounts.forEach((id, count) -> {
                List<SlotData> availableSlots = slots.get(worldId, id);
                if (availableSlots == null) {
                    throw new IllegalStateException("No incubator slots found for %s:%s".formatted(worldId, id));
                }
                if (count < 0 || count > availableSlots.size()) {
                    throw new IllegalStateException(
                            "Invalid initial incubator slot count for %s:%s: %s, available: %s"
                                    .formatted(worldId, id, count, availableSlots.size())
                    );
                }

                for (int index = 0; index < count; index++) {
                    int slotId = Slot.getSlotId(worldId, id, index);
                    if (simulatorPlayer.getIncubatorSlot(slotId).isEmpty()) {
                        IncubatorSlot incubatorSlot = new IncubatorSlot(id, worldId, index);
                        simulatorPlayer.getIncubatorSlots().put(slotId, incubatorSlot);
                    }
                }
            });
        });
        incubatorConfig.get().getFactorySlots().forEach((worldId, slotCounts) -> {
            slotCounts.forEach((id, count) -> {
                List<SlotData> availableSlots = slots.get(worldId, id);
                if (availableSlots == null) {
                    throw new IllegalStateException("No factory slots found for %s:%s".formatted(worldId, id));
                }
                if (count < 0 || count > availableSlots.size()) {
                    throw new IllegalStateException(
                            "Invalid initial factory slot count for %s:%s: %s, available: %s"
                                    .formatted(worldId, id, count, availableSlots.size())
                    );
                }

                for (int index = 0; index < count; index++) {
                    int slotId = Slot.getSlotId(worldId, id, index);
                    if (simulatorPlayer.getFactorySlot(slotId).isEmpty()) {
                        FactorySlot factorySlot = new FactorySlot(id, worldId, index);
                        simulatorPlayer.getFactorySlots().put(slotId, factorySlot);
                    }
                }
            });
        });
    }

    private String getDisplayName(Slot slot) {
        SimulatorWorld simulatorWorld = worldService.requireWorld(slot.getWorldId());
        return simulatorWorld.getDisplayName() + ", Слот #" + (slot.getIndex() + 1);
    }

    public void normalizeSlots(Collection<IncubatorSlot> incubatorSlots) {
        for (IncubatorSlot incubatorSlot : incubatorSlots) {
            incubatorSlot.setDisplayName(getDisplayName(incubatorSlot));

            if (incubatorSlot.getEgg() != null) {
                gameObjectService.normalize(incubatorSlot.getEgg());
            }
            if (incubatorSlot.getAlien() != null) {
                gameObjectService.normalize(incubatorSlot.getAlien());
            }
        }
    }

    public void normalizeFactorySlots(Collection<FactorySlot> factorySlots) {
        for (FactorySlot factorySlot : factorySlots) {
            factorySlot.setDisplayName(getDisplayName(factorySlot));

            if (factorySlot.getAlien() != null) {
                gameObjectService.normalize(factorySlot.getAlien());
            }
        }
    }

    public void initializeSlots(AlienSimulatorPlayer simulatorPlayer,
                                Collection<IncubatorSlot> playerSlots) {
        Set<IncubatorSlotModel> addModels = new HashSet<>();
        Set<IncubatorSlotModel> updateModels = new HashSet<>();
        for (IncubatorSlot playerSlot : playerSlots) {
            GameObject occupant = playerSlot.getEgg() != null ? playerSlot.getEgg() : playerSlot.getAlien();
            initializeSlotModel(simulatorPlayer, playerSlot, occupant, addModels, updateModels);
        }

        visualObjectService.addVisualObjects(addModels);
        visualObjectService.updateVisualObjects(updateModels);
    }

    public void initializeFactorySlots(AlienSimulatorPlayer simulatorPlayer,
                                       Collection<FactorySlot> playerSlots) {
        Set<IncubatorSlotModel> addModels = new HashSet<>();
        Set<IncubatorSlotModel> updateModels = new HashSet<>();
        for (FactorySlot playerSlot : playerSlots) {
            initializeSlotModel(simulatorPlayer, playerSlot, playerSlot.getAlien(), addModels, updateModels);
        }

        visualObjectService.addVisualObjects(addModels);
        visualObjectService.updateVisualObjects(updateModels);
    }

    private void initializeSlotModel(AlienSimulatorPlayer simulatorPlayer,
                                     Slot playerSlot,
                                     GameObject occupant,
                                     Set<IncubatorSlotModel> addModels,
                                     Set<IncubatorSlotModel> updateModels) {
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
        model.setDisplayName(playerSlot.getDisplayName());
        model.setOccupant(occupant);
        model.setFactorySlot(playerSlot instanceof FactorySlot);
        model.setMaxTier(alienService.getMaxTier());
    }

    public void destroySlots(AlienSimulatorPlayer simulatorPlayer) {
        Set<IncubatorSlotModel> models = Stream.concat(
                simulatorPlayer.getIncubatorSlots().values().stream(),
                simulatorPlayer.getFactorySlots().values().stream()
        ).map(Slot::getCurrentModel).filter(Objects::nonNull).collect(Collectors.toSet());
        visualObjectService.removeVisualObjects(models);
    }

    public void placeEgg(AlienSimulatorPlayer simulatorPlayer,
                         AlienEgg egg,
                         IncubatorSlot incubatorSlot) {
        if (incubatorSlot.getEgg() != null) {
            throw new IllegalStateException("Slot is already occupied");
        }
        simulatorPlayer.getFactorySlot(incubatorSlot.getSlotId())
                .filter(factorySlot -> factorySlot.getAlien() != null)
                .ifPresent(_ -> {
                    throw new IllegalStateException("Factory slot is already occupied");
                });

        playerService.takeItem(simulatorPlayer, egg);
        incubatorSlot.placeGrowingEgg(egg);
        initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
        log.info("Placed egg in incubator slot. playerId={}, incubatorSlot={}, eggId={}",
                simulatorPlayer.getId(), incubatorSlot.getSlotId(), egg.getId());
    }

    public void placeAlien(AlienSimulatorPlayer simulatorPlayer,
                           Alien alien,
                           FactorySlot factorySlot) {
        if (factorySlot.getAlien() != null) {
            throw new IllegalStateException("Slot is already occupied");
        }
        simulatorPlayer.getIncubatorSlot(factorySlot.getSlotId())
                .filter(incubatorSlot -> incubatorSlot.getEgg() != null || incubatorSlot.getAlien() != null)
                .ifPresent(_ -> {
                    throw new IllegalStateException("Incubator slot is already occupied");
                });

        playerService.takeItem(simulatorPlayer, alien);
        factorySlot.setAlien(alien);
        initializeFactorySlots(simulatorPlayer, Set.of(factorySlot));
        log.info("Placed alien in factory slot. playerId={}, factorySlot={}, alienId={}",
                simulatorPlayer.getId(), factorySlot.getSlotId(), alien.getId());
    }

    public boolean moveAlienToFactory(AlienSimulatorPlayer simulatorPlayer,
                                      IncubatorSlot incubatorSlot) {
        Alien alien = incubatorSlot.getAlien();
        if (alien == null) {
            return false;
        }

        Optional<FactorySlot> freeFactorySlot = simulatorPlayer.getFactorySlots(incubatorSlot.getWorldId()).stream()
                .sorted(Comparator.comparingInt(Slot::getIndex))
                .filter(factorySlot -> factorySlot.getAlien() == null)
                .findFirst();
        if (freeFactorySlot.isEmpty()) {
            return false;
        }

        FactorySlot factorySlot = freeFactorySlot.get();
        incubatorSlot.setAlien(null);
        factorySlot.setAlien(alien);
        initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
        initializeFactorySlots(simulatorPlayer, Set.of(factorySlot));
        log.info("Moved hatched alien to factory slot. playerId={}, incubatorSlot={}, factorySlot={}, alienId={}",
                simulatorPlayer.getId(), incubatorSlot.getSlotId(), factorySlot.getSlotId(), alien.getId());
        return true;
    }

    public void mergeFactoryAliens(AlienSimulatorPlayer simulatorPlayer, String worldId) {
        List<FactorySlot> factorySlots = simulatorPlayer.getFactorySlots(worldId).stream()
                .sorted(Comparator.comparingInt(Slot::getIndex))
                .toList();

        boolean merged;
        do {
            merged = false;
            for (int i = 0; i < factorySlots.size(); i++) {
                Alien first = factorySlots.get(i).getAlien();
                if (first == null) continue;

                for (int j = i + 1; j < factorySlots.size(); j++) {
                    Alien second = factorySlots.get(j).getAlien();
                    if (second == null) continue;

                    Alien mergedAlien = alienService.mergeAliens(first, second);
                    if (mergedAlien == null) continue;

                    FactorySlot target = factorySlots.get(i);
                    FactorySlot consumed = factorySlots.get(j);
                    consumed.setAlien(null);
                    target.setAlien(mergedAlien);
                    initializeFactorySlots(simulatorPlayer, Set.of(target, consumed));
                    log.info("Auto-merged factory aliens. playerId={}, factorySlot={}, alienId={}",
                            simulatorPlayer.getId(), target.getSlotId(), mergedAlien.getId());
                    merged = true;
                    break;
                }
                if (merged) break;
            }
        } while (merged);
    }

    public boolean mergeFactorySlots(AlienSimulatorPlayer simulatorPlayer,
                                     FactorySlot target,
                                     FactorySlot source) {
        Alien first = target.getAlien();
        Alien second = source.getAlien();
        if (first == null || second == null || !alienService.canMerge(first, second)) {
            return false;
        }

        source.setAlien(null);
        target.setAlien(alienService.mergeAliens(first, second));
        initializeFactorySlots(simulatorPlayer, Set.of(target, source));

        Alien merged = target.getAlien();
        Notification notification = new Notification()
                .setMessage("Скрещивание успешно! Вы получили пришельца %s«%s»§r (тир §a%s§r)§r".formatted(
                        merged.getDisplayName(),
                        merged.getRarity().getTextColor(),
                        NumberUtils.toRoman(merged.getTier())
                ))
                .setStoreInHistory(true);
        NotificationService.send(simulatorPlayer, notification);

        log.info("Manually merged factory aliens. playerId={}, targetFactorySlot={}, sourceFactorySlot={}, alienId={}",
                simulatorPlayer.getId(), target.getSlotId(), source.getSlotId(), merged.getId());
        return true;
    }

    public void removeOccupant(AlienSimulatorPlayer simulatorPlayer,
                               IncubatorSlot incubatorSlot) {
        AlienEgg egg = incubatorSlot.getEgg();
        if (egg != null) {
            if (playerService.addItem(simulatorPlayer, egg)) {
                incubatorSlot.removeGrowingEgg();
                initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
            }
            return;
        }

        Alien alien = incubatorSlot.getAlien();
        if (alien != null) {
            if (playerService.addItem(simulatorPlayer, alien)) {
                incubatorSlot.setAlien(null);
                initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
            }
            return;
        }

        simulatorPlayer.getFactorySlot(incubatorSlot.getSlotId()).ifPresent(factorySlot -> {
            Alien factoryAlien = factorySlot.getAlien();
            if (factoryAlien != null && playerService.addItem(simulatorPlayer, factoryAlien)) {
                factorySlot.setAlien(null);
                initializeFactorySlots(simulatorPlayer, Set.of(factorySlot));
            }
        });
    }

    public void removeOccupant(AlienSimulatorPlayer simulatorPlayer,
                               FactorySlot factorySlot) {
        Alien alien = factorySlot.getAlien();
        if (alien != null) {
            if (playerService.addItem(simulatorPlayer, alien)) {
                factorySlot.setAlien(null);
                initializeFactorySlots(simulatorPlayer, Set.of(factorySlot));
                log.info("Removed alien from factory slot. playerId={}, factorySlot={}, alienId={}",
                        simulatorPlayer.getId(), factorySlot.getSlotId(), alien.getId());
            }
        }
    }

    private record SlotData(String id, String worldId, Location location) {

    }

}
