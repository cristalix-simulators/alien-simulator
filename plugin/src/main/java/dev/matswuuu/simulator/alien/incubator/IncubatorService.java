package dev.matswuuu.simulator.alien.incubator;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.config.AutoIncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.incubator.config.SlotDefinition;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.alien.requirement.config.ApplyEvoliteRequirement;
import dev.matswuuu.simulator.alien.requirement.config.MergeAlienRequirement;
import dev.matswuuu.simulator.alien.requirement.config.PlaceEggRequirement;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.util.SoundUtils;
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
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

@Slf4j
public class IncubatorService {

    private final Table<String, String, List<SlotData>> slots = HashBasedTable.create();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;
    private final AlienService alienService;
    private final MenuService menuService;
    private final ConfigSupplier<IncubatorConfig> incubatorConfig;
    private final RequirementService requirementService;
    private final AlienProductionStatsService productionStatsService;

    public IncubatorService(VisualObjectService visualObjectService,
                            SimulatorWorldService worldService,
                            GameObjectService gameObjectService,
                            AlienSimulatorPlayerService playerService,
                            AlienService alienService,
                            MenuService menuService,
                            ConfigSupplier<IncubatorConfig> incubatorSlotConfig,
                            RequirementService requirementService,
                            AlienProductionStatsService productionStatsService) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.alienService = alienService;
        this.menuService = menuService;
        this.incubatorConfig = incubatorSlotConfig;
        this.requirementService = requirementService;
        this.productionStatsService = productionStatsService;
        init(incubatorSlotConfig.get());
    }

    private void init(IncubatorConfig incubatorConfig) {
        for (SimulatorWorld simulatorWorld : worldService.getWorlds()) {
            BaseWorld map = simulatorWorld.getMap();
            map.getPoints(SlotDefinition.SPAWN_POINT).stream()
                    .sorted(
                            Comparator.<WorldPoint>comparingDouble(point -> point.getLocation().getX())
                                    .thenComparingDouble(point -> point.getLocation().getZ())
                    )
                    .forEach(this::addSlot);
        }

        validateSlotCounts("incubator", incubatorConfig.getInitialSlots(), Integer::intValue);
        validateSlotCounts("factory", incubatorConfig.getFactorySlots(), Integer::intValue);
        validateSlotCounts("auto incubator", incubatorConfig.getAutoIncubatorSlots(), List::size);
    }

    private <T> void validateSlotCounts(String type,
                                        Map<String, Map<String, T>> configuredSlots,
                                        ToIntFunction<T> countExtractor) {
        configuredSlots.forEach((worldId, slotsById) ->
                slotsById.forEach((id, value) -> {
                    List<SlotData> availableSlots = slots.get(worldId, id);
                    if (availableSlots == null) {
                        throw new IllegalStateException("No %s slots found for %s:%s".formatted(type, worldId, id));
                    }
                    int count = countExtractor.applyAsInt(value);
                    if (count < 0 || count > availableSlots.size()) {
                        throw new IllegalStateException(
                                "Invalid %s slot count for %s:%s: %s, available: %s"
                                        .formatted(type, worldId, id, count, availableSlots.size())
                        );
                    }
                })
        );
    }

    private void addSlot(WorldPoint point) {
        SimulatorWorld simulatorWorld = worldService.requireWorld(point.getWorld());
        String worldId = simulatorWorld.getId();
        String[] tag = point.getTag().split(" ");

        String id = tag[0];
        SlotDefinition slotDefinition = getSlotDefinition(id)
                .orElseThrow(() -> new IllegalStateException("Unknown slot id on %s:%s".formatted(worldId, point.getLocation().toVector())));

        String[] coordinates = (String[]) ArrayUtils.subarray(tag, 1, tag.length);
        Location location = point.getAdjustedLocation(coordinates);
        int index = Objects.requireNonNullElse(slots.get(worldId, id), List.of()).size();
        int slotId = Slot.getSlotId(worldId, id, index);

        IncubatorSlotModel model = new IncubatorSlotModel(location);
        model.setLocationAndRotation(location);
        model.setModelDisplay(slotDefinition.getModelDisplay());
        model.setSlotId(slotId);
        model.setDisplayName(getDisplayName(slotDefinition, worldId, index));
        model.setSlotType(incubatorConfig.get().getSlotType(id));
        model.setMaxTier(alienService.getMaxTier());
        model.setOccupantProvider(viewer ->
                viewer.getIncubatorSlot(slotId)
                        .map(slot -> slot.getEgg() == null ? slot.getAlien() : slot.getEgg())
                        .or(() -> viewer.getFactorySlot(slotId).map(FactorySlot::getAlien))
                        .or(() -> viewer.getAutoIncubatorSlot(slotId).map(AutoIncubatorSlot::getEgg))
                        .orElse(null)
        );
        model.setAvailableProvider(viewer ->
                viewer.getIncubatorSlot(slotId).map(Slot.class::cast)
                        .or(() -> viewer.getFactorySlot(slotId))
                        .or(() -> viewer.getAutoIncubatorSlot(slotId))
                        .map(Slot::isAvailable)
                        .orElse(false)
        );
        visualObjectService.addVisualObjects(model);
        TableUtils.listAdd(slots, worldId, id, new SlotData(id, worldId, location, model));
    }

    public Optional<SlotDefinition> getSlotDefinition(String id) {
        return incubatorConfig.get().getSlots().stream()
                .filter(slotDefinition -> slotDefinition.getId().equals(id))
                .findFirst();
    }

    public SlotDefinition requireSlotDefinition(String id) {
        return getSlotDefinition(id)
                .orElseThrow(() -> new IllegalStateException("Slot not found for id: %s".formatted(id)));
    }

    public void initializeInitialSlots(AlienSimulatorPlayer simulatorPlayer) {
        removeStaleSlots(simulatorPlayer);
        incubatorConfig.get().getInitialSlots().forEach((worldId, slotCounts) -> {
            slotCounts.forEach((id, count) -> {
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
                for (int index = 0; index < count; index++) {
                    int slotId = Slot.getSlotId(worldId, id, index);
                    if (simulatorPlayer.getFactorySlot(slotId).isEmpty()) {
                        FactorySlot factorySlot = new FactorySlot(id, worldId, index);
                        simulatorPlayer.getFactorySlots().put(slotId, factorySlot);
                    }
                }
            });
        });
        incubatorConfig.get().getAutoIncubatorSlots().forEach((worldId, slotDefinitions) -> {
            slotDefinitions.forEach((id, definitions) -> {
                for (int index = 0; index < definitions.size(); index++) {
                    int slotId = Slot.getSlotId(worldId, id, index);
                    if (simulatorPlayer.getAutoIncubatorSlot(slotId).isEmpty()) {
                        AutoIncubatorSlot autoIncubatorSlot = new AutoIncubatorSlot(id, worldId, index);
                        simulatorPlayer.getAutoIncubatorSlots().put(slotId, autoIncubatorSlot);
                    }
                }
            });
        });
    }

    /**
     * Drops saved slots that the current config no longer defines, together with their eggs and aliens.
     * Slot ids only encode world, id and index, so a stale slot would otherwise shadow a slot of another
     * type configured at the same position.
     */
    private void removeStaleSlots(AlienSimulatorPlayer simulatorPlayer) {
        IncubatorConfig config = incubatorConfig.get();
        removeStaleSlots(simulatorPlayer, simulatorPlayer.getIncubatorSlots(),
                slot -> isWithinCount(config.getInitialSlots(), slot));
        removeStaleSlots(simulatorPlayer, simulatorPlayer.getFactorySlots(),
                slot -> isWithinCount(config.getFactorySlots(), slot));
        removeStaleSlots(simulatorPlayer, simulatorPlayer.getAutoIncubatorSlots(),
                slot -> config.getAutoIncubatorSlot(slot.getWorldId(), slot.getId(), slot.getIndex()).isPresent());
    }

    private <S extends Slot> void removeStaleSlots(AlienSimulatorPlayer simulatorPlayer,
                                                   Map<Integer, S> playerSlots,
                                                   Predicate<S> configured) {
        playerSlots.values().removeIf(slot -> {
            if (configured.test(slot)) return false;

            log.info("Removed stale slot. playerId={}, slotType={}, slotId={}, worldId={}, id={}, index={}",
                    simulatorPlayer.getId(), slot.getClass().getSimpleName(), slot.getSlotId(),
                    slot.getWorldId(), slot.getId(), slot.getIndex());
            return true;
        });
    }

    private static boolean isWithinCount(Map<String, Map<String, Integer>> slotCounts, Slot slot) {
        int count = slotCounts.getOrDefault(slot.getWorldId(), Map.of()).getOrDefault(slot.getId(), 0);
        return slot.getIndex() >= 0 && slot.getIndex() < count;
    }

    private String getDisplayName(SlotDefinition slotDefinition, String worldId, int index) {
        SimulatorWorld simulatorWorld = worldService.requireWorld(worldId);
        String displayName = slotDefinition.getDisplayName();
        if (displayName.startsWith("i18n.")) {
            return SimulatorI18n.of(displayName, simulatorWorld.getDisplayName(), index + 1);
        } else {
            return displayName
                    .replace("%location%", simulatorWorld.getDisplayName())
                    .replace("%index%", String.valueOf(index + 1));
        }
    }

    private boolean isAvailable(AlienSimulatorPlayer simulatorPlayer,
                                SlotDefinition slotDefinition) {
        return slotDefinition.isFree()
                || simulatorPlayer.hasPerk(AdditionalSlotsDonateProcessor.DONATE_ID);
    }

    public void normalizeSlots(AlienSimulatorPlayer simulatorPlayer) {
        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            SlotDefinition slotDefinition = requireSlotDefinition(incubatorSlot.getId());

            incubatorSlot.setDisplayName(getDisplayName(
                    slotDefinition, incubatorSlot.getWorldId(), incubatorSlot.getIndex()));
            incubatorSlot.setAvailable(isAvailable(simulatorPlayer, slotDefinition));

            if (incubatorSlot.getEgg() != null) {
                gameObjectService.normalize(incubatorSlot.getEgg());
            }
            if (incubatorSlot.getAlien() != null) {
                gameObjectService.normalize(incubatorSlot.getAlien());
            }
        }

        for (FactorySlot factorySlot : simulatorPlayer.getFactorySlots().values()) {
            SlotDefinition slotDefinition = requireSlotDefinition(factorySlot.getId());

            factorySlot.setDisplayName(getDisplayName(
                    slotDefinition, factorySlot.getWorldId(), factorySlot.getIndex()));
            factorySlot.setAvailable(isAvailable(simulatorPlayer, slotDefinition));

            if (factorySlot.getAlien() != null) {
                gameObjectService.normalize(factorySlot.getAlien());
            }
        }

        for (AutoIncubatorSlot autoIncubatorSlot : simulatorPlayer.getAutoIncubatorSlots().values()) {
            SlotDefinition slotDefinition = requireSlotDefinition(autoIncubatorSlot.getId());

            autoIncubatorSlot.setDisplayName(getDisplayName(
                    slotDefinition, autoIncubatorSlot.getWorldId(), autoIncubatorSlot.getIndex()));
            // Availability depends on the slot requirements and is refreshed by AutoIncubatorService on every tick.
            autoIncubatorSlot.setAvailable(incubatorConfig.get()
                    .getAutoIncubatorSlot(autoIncubatorSlot.getWorldId(), autoIncubatorSlot.getId(), autoIncubatorSlot.getIndex())
                    .map(definition -> areRequirementsCompleted(simulatorPlayer, definition))
                    .orElse(false));

            if (autoIncubatorSlot.getEgg() != null) {
                gameObjectService.normalize(autoIncubatorSlot.getEgg());
            }
            gameObjectService.normalize(autoIncubatorSlot.getInputEggs());
            gameObjectService.normalize(autoIncubatorSlot.getOutputAliens());
        }
    }

    public void updateSlots(AlienSimulatorPlayer simulatorPlayer, Collection<Slot> playerSlots) {
        Set<IncubatorSlotModel> updateModels = playerSlots.stream()
                .map(this::getSlotModel)
                .collect(Collectors.toSet());
        visualObjectService.updateViewers(simulatorPlayer, updateModels);
    }

    private IncubatorSlotModel getSlotModel(Slot playerSlot) {
        List<SlotData> slots = this.slots.get(playerSlot.getWorldId(), playerSlot.getId());
        if (slots == null || playerSlot.getIndex() >= slots.size()) {
            throw new IllegalStateException("No slot slots found for %s:%s:%s"
                    .formatted(playerSlot.getWorldId(), playerSlot.getId(), playerSlot.getIndex()));
        }
        return slots.get(playerSlot.getIndex()).model;
    }

    public void placeEgg(AlienSimulatorPlayer simulatorPlayer,
                         AlienEgg egg,
                         IncubatorSlot incubatorSlot) {
        if (!incubatorSlot.isAvailable()) {
            throw new IllegalStateException("Incubator slot not available");
        }
        if (incubatorSlot.getEgg() != null || incubatorSlot.getAlien() != null) {
            throw new IllegalStateException("Slot is already occupied");
        }

        simulatorPlayer.getFactorySlot(incubatorSlot.getSlotId())
                .filter(factorySlot -> factorySlot.getAlien() != null)
                .ifPresent(_ -> {
                    throw new IllegalStateException("Factory slot is already occupied");
                });

        playerService.takeItem(simulatorPlayer, egg);
        incubatorSlot.placeGrowingEgg(egg);
        updateSlots(simulatorPlayer, Set.of(incubatorSlot));
        requirementService.callListeners(
                simulatorPlayer,
                PlaceEggRequirement.class,
                new RequirementListener.Context(Map.of(
                        PlaceEggRequirement.QUANTITY, new BigNumber(1)
                ))
        );
        log.info("Placed egg in incubator slot. playerId={}, incubatorSlot={}, eggId={}",
                simulatorPlayer.getId(), incubatorSlot.getSlotId(), egg.getId());
        SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getPlaceOccupantSound());
    }

    public void placeAlien(AlienSimulatorPlayer simulatorPlayer,
                           Alien alien,
                           FactorySlot factorySlot) {
        if (!factorySlot.isAvailable()) {
            throw new IllegalStateException("Factory slot not available");
        }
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
        updateSlots(simulatorPlayer, Set.of(factorySlot));
        log.info("Placed alien in factory slot. playerId={}, factorySlot={}, alienId={}",
                simulatorPlayer.getId(), factorySlot.getSlotId(), alien.getId());

        simulatorPlayer.invalidateStatCache();
        invalidateProductionStats(simulatorPlayer);
        SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getPlaceOccupantSound());
    }

    public boolean moveAlienToFactory(AlienSimulatorPlayer simulatorPlayer,
                                      IncubatorSlot incubatorSlot) {
        Alien alien = incubatorSlot.getAlien();
        if (alien == null) {
            return false;
        }

        Optional<FactorySlot> freeFactorySlot = simulatorPlayer.getFactorySlots(incubatorSlot.getWorldId()).stream()
                .sorted(Comparator.comparingInt(Slot::getIndex))
                .filter(Slot::isAvailable)
                .filter(factorySlot -> factorySlot.getAlien() == null)
                .findFirst();
        if (freeFactorySlot.isEmpty()) {
            return false;
        }

        FactorySlot factorySlot = freeFactorySlot.get();
        incubatorSlot.setAlien(null);
        factorySlot.setAlien(alien);
        updateSlots(simulatorPlayer, Set.of(incubatorSlot, factorySlot));
        simulatorPlayer.invalidateStatCache();
        invalidateProductionStats(simulatorPlayer);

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
                    updateSlots(simulatorPlayer, Set.of(target, consumed));
                    requirementService.callListeners(
                            simulatorPlayer,
                            MergeAlienRequirement.class,
                            new RequirementListener.Context(Map.of(
                                    MergeAlienRequirement.QUANTITY, new BigNumber(1)
                            ))
                    );
                    log.info("Auto-merged factory aliens. playerId={}, factorySlot={}, alienId={}",
                            simulatorPlayer.getId(), target.getSlotId(), mergedAlien.getId());
                    merged = true;
                    break;
                }
                if (merged) break;
            }
        } while (merged);

        simulatorPlayer.invalidateStatCache();
        invalidateProductionStats(simulatorPlayer);
    }

    public boolean mergeFactorySlots(AlienSimulatorPlayer simulatorPlayer,
                                     FactorySlot target,
                                     FactorySlot source) {
        if (!target.isAvailable() || !source.isAvailable()) {
            throw new IllegalStateException("Factory slot not available");
        }

        Alien first = target.getAlien();
        Alien second = source.getAlien();
        if (first == null || second == null || !alienService.canMerge(first, second)) {
            return false;
        }

        // The result lands in source and target is emptied. Read it back off source for the notification
        // and the log - reading target, which the line above just cleared, threw a NullPointerException on
        // every manual merge.
        Alien merged = alienService.mergeAliens(first, second);
        source.setAlien(merged);
        target.setAlien(null);
        updateSlots(simulatorPlayer, Set.of(target, source));
        requirementService.callListeners(
                simulatorPlayer,
                MergeAlienRequirement.class,
                new RequirementListener.Context(Map.of(
                        MergeAlienRequirement.QUANTITY, new BigNumber(1)
                ))
        );

        Notification notification = new Notification()
                .setMessage(SimulatorI18n.of(
                        AlienI18n.MERGE_SUCCESS,
                        merged.getDisplayNameColor(),
                        merged.getDisplayName(),
                        NumberUtils.toRoman(merged.getTier())
                ))
                .setStoreInHistory(true);
        NotificationService.send(simulatorPlayer, notification);

        log.info("Manually merged factory aliens. playerId={}, targetFactorySlot={}, sourceFactorySlot={}, alienId={}",
                simulatorPlayer.getId(), target.getSlotId(), source.getSlotId(), merged.getId());
        simulatorPlayer.invalidateStatCache();
        invalidateProductionStats(simulatorPlayer);
        SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getAlienMergeSound());
        return true;
    }

    public void setAlienLocked(AlienSimulatorPlayer simulatorPlayer,
                               Slot slot,
                               Alien alien,
                               boolean locked) {
        if (alien.isLocked() == locked) return;

        alien.setLocked(locked);
        updateSlots(simulatorPlayer, Set.of(slot));
        log.info("Changed alien lock. playerId={}, slotId={}, alienId={}, locked={}",
                simulatorPlayer.getId(), slot.getSlotId(), alien.getId(), locked);
    }

    public void removeOccupant(AlienSimulatorPlayer simulatorPlayer,
                               IncubatorSlot incubatorSlot) {
        if (!incubatorSlot.isAvailable()) {
            throw new IllegalStateException("Incubator slot not available");
        }

        AlienEgg egg = incubatorSlot.getEgg();
        if (egg != null) {
            if (playerService.addItem(simulatorPlayer, egg)) {
                incubatorSlot.removeGrowingEgg();
                updateSlots(simulatorPlayer, Set.of(incubatorSlot));
                SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getRemoveOccupantSound());
            }
            return;
        }

        Alien alien = incubatorSlot.getAlien();
        if (alien != null) {
            if (playerService.addItem(simulatorPlayer, alien)) {
                incubatorSlot.setAlien(null);
                updateSlots(simulatorPlayer, Set.of(incubatorSlot));
                SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getRemoveOccupantSound());
            }
            return;
        }

        simulatorPlayer.getFactorySlot(incubatorSlot.getSlotId()).ifPresent(factorySlot -> {
            Alien factoryAlien = factorySlot.getAlien();
            if (factoryAlien != null && playerService.addItem(simulatorPlayer, factoryAlien)) {
                factorySlot.setAlien(null);
                updateSlots(simulatorPlayer, Set.of(factorySlot));
                simulatorPlayer.invalidateStatCache();
                invalidateProductionStats(simulatorPlayer);
                SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getRemoveOccupantSound());
            }
        });
    }

    public void removeOccupant(AlienSimulatorPlayer simulatorPlayer,
                               FactorySlot factorySlot) {
        Alien alien = factorySlot.getAlien();
        if (alien == null) return;

        if (playerService.addItem(simulatorPlayer, alien)) {
            factorySlot.setAlien(null);
            updateSlots(simulatorPlayer, Set.of(factorySlot));
            log.info("Removed alien from factory slot. playerId={}, factorySlot={}, alienId={}",
                    simulatorPlayer.getId(), factorySlot.getSlotId(), alien.getId());

            simulatorPlayer.invalidateStatCache();
            invalidateProductionStats(simulatorPlayer);
            SoundUtils.play(simulatorPlayer.getPlayer(), incubatorConfig.get().getRemoveOccupantSound());
        }
    }

    public boolean applyEvolution(AlienSimulatorPlayer simulatorPlayer,
                                  Slot slot,
                                  Alien alien,
                                  Evolite evolite,
                                  AlienEvolutionDefinition evolutionDefinition,
                                  boolean consumeSelector) {
        int maxEvolutions = alienService.getEvolutionsRange(alien.getRarity()).getMax();
        if (alien.getEvolutions().size() >= maxEvolutions) {
            menuService.showError(simulatorPlayer,
                    SimulatorI18n.of(AlienI18n.ALIEN_MAX_EVOLUTIONS, maxEvolutions));
            return false;
        }

        boolean alreadyHasEvolution = alien.getEvolutions().stream()
                .anyMatch(evolution -> evolution.getName().equals(evolutionDefinition.getName()));
        if (alreadyHasEvolution) {
            menuService.showError(simulatorPlayer,
                    SimulatorI18n.of(AlienI18n.ALIEN_ALREADY_HAS_EVOLUTION, evolutionDefinition.getDisplayName()));
            return false;
        }

        if (consumeSelector) {
            EvolutionSelector selector = simulatorPlayer.getInventory()
                    .<EvolutionSelector>getItem(EvolutionSelector.TYPE)
                    .orElse(null);
            if (selector == null) {
                menuService.showError(simulatorPlayer, SimulatorI18n.of(AlienI18n.NO_EVOLUTION_SELECTOR));
                return false;
            }

            playerService.takeItem(simulatorPlayer, selector, new BigNumber(1));
        }

        AlienEvolution evolution = gameObjectService.create(evolutionDefinition);
        alien.getEvolutions().add(evolution);
        gameObjectService.normalize(alien);
        playerService.takeItem(simulatorPlayer, evolite, new BigNumber(1));
        updateSlots(simulatorPlayer, Set.of(slot));
        simulatorPlayer.invalidateStatCache();
        invalidateProductionStats(simulatorPlayer);

        NotificationService.success(simulatorPlayer, AlienI18n.EVOLUTION_ADDED,
                alien.getDisplayNameColor(),
                alien.getDisplayName(),
                evolutionDefinition.getRarity().getTextColor(),
                evolutionDefinition.getDisplayName()
        );
        log.info("Applied evolution. playerId={}, slotId={}, alienId={}, evolution={}",
                simulatorPlayer.getId(), slot.getSlotId(), alien.getId(), evolution.getName());

        requirementService.callListeners(
                simulatorPlayer,
                ApplyEvoliteRequirement.class,
                new RequirementListener.Context(Map.of(
                        ApplyEvoliteRequirement.QUANTITY, new BigNumber(1)
                ))
        );

        return true;
    }

    public boolean clearEvolution(AlienSimulatorPlayer simulatorPlayer,
                                  Slot slot,
                                  Alien alien,
                                  AlienEvolution evolution) {
        if (!alien.getEvolutions().contains(evolution)) {
            menuService.showError(simulatorPlayer,
                    SimulatorI18n.of(AlienI18n.ALIEN_HAS_NO_EVOLUTION, evolution.getDisplayName()));
            return false;
        }

        EvolutionCleanser cleanser = simulatorPlayer.getInventory()
                .<EvolutionCleanser>getItem(EvolutionCleanser.TYPE)
                .orElse(null);
        if (cleanser == null) {
            menuService.showError(simulatorPlayer, SimulatorI18n.of(AlienI18n.NO_EVOLUTION_CLEANSER));
            return false;
        }

        alien.getEvolutions().remove(evolution);
        gameObjectService.normalize(alien);
        playerService.takeItem(simulatorPlayer, cleanser, new BigNumber(1));
        updateSlots(simulatorPlayer, Set.of(slot));
        simulatorPlayer.invalidateStatCache();
        invalidateProductionStats(simulatorPlayer);

        NotificationService.success(simulatorPlayer, AlienI18n.EVOLUTION_REMOVED, evolution.getDisplayName());
        log.info("Cleared evolution. playerId={}, slotId={}, alienId={}, evolution={}",
                simulatorPlayer.getId(), slot.getSlotId(), alien.getId(), evolution.getName());
        return true;
    }

    private void invalidateProductionStats(AlienSimulatorPlayer simulatorPlayer) {
        if (productionStatsService != null) {
            productionStatsService.invalidate(simulatorPlayer.getId());
        }
    }

    private record SlotData(String id,
                            String worldId,
                            Location location,
                            IncubatorSlotModel model) {

    }

    public boolean areRequirementsCompleted(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlotDefinition definition) {
        PlayerRequirementContext context = new PlayerRequirementContext(simulatorPlayer);
        return definition.getRequirements().stream()
                .allMatch(requirement -> requirementService.isRequirementCompleted(context, requirement));
    }

}
