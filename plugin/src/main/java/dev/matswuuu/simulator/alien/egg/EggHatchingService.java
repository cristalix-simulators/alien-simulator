package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.egg.config.AlienEggConfig;
import dev.matswuuu.simulator.alien.egg.config.AlienEggDefinition;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.AutoMergeDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.requirement.config.GrowAlienRequirement;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class EggHatchingService {

    private final GameObjectService gameObjectService;
    private final SimulatorWorldService worldService;
    private final IncubatorService incubatorService;
    private final RequirementService requirementService;
    private final ConfigSupplier<AlienEggConfig> eggConfig;
    private volatile Map<String, AlienEggDefinition> eggDefinitionsByAlienId;
    private long lastHatchTimeMillis = System.currentTimeMillis();

    public EggHatchingService(GameObjectService gameObjectService,
                              SimulatorWorldService worldService,
                              IncubatorService incubatorService,
                              RequirementService requirementService,
                              ConfigSupplier<AlienEggConfig> eggConfig) {
        this.gameObjectService = gameObjectService;
        this.worldService = worldService;
        this.incubatorService = incubatorService;
        this.requirementService = requirementService;
        this.eggConfig = eggConfig;
        this.eggDefinitionsByAlienId = buildEggDefinitionsByAlienId();
        eggConfig.onReload(_ -> this.eggDefinitionsByAlienId = buildEggDefinitionsByAlienId());
    }

    public void hatch() {
        long now = System.currentTimeMillis();
        long elapsedMillis = Math.max(0, now - lastHatchTimeMillis);
        lastHatchTimeMillis = now;
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            checkEggs(simulatorPlayer, elapsedMillis);
            moveHatchedAliensToFactory(simulatorPlayer);
        }
    }

    private void moveHatchedAliensToFactory(AlienSimulatorPlayer simulatorPlayer) {
        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            Alien alien = incubatorSlot.getAlien();
            if (alien == null) continue;

            boolean claimedByAutoGrower = simulatorPlayer.getAutoGrower(incubatorSlot.getWorldId())
                    .filter(autoGrower -> autoGrower.isSlotUsed(incubatorSlot.getSlotId(), alien.getId()))
                    .isPresent();
            if (claimedByAutoGrower) continue;

            incubatorService.moveAlienToFactory(simulatorPlayer, incubatorSlot);
        }

        if (simulatorPlayer.getPurchasedDonate().containsKey(AutoMergeDonateProcessor.DONATE_ID)
                && simulatorPlayer.<AlienPlayerSettings>getSettings().isEnableAutoMerge()) {
            simulatorPlayer.getFactorySlots().values().stream()
                    .map(Slot::getWorldId)
                    .distinct()
                    .forEach(worldId -> incubatorService.mergeFactoryAliens(simulatorPlayer, worldId));
        }
    }

    private void checkEggs(AlienSimulatorPlayer simulatorPlayer, long elapsedMillis) {
        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            AlienEgg egg = incubatorSlot.getEgg();
            if (egg == null) continue;

            long grownMillis = egg.getGrowMillis() + elapsedMillis;
            if (egg.getGrowDuration() != null) {
                grownMillis = Math.min(grownMillis, egg.getGrowDuration().toMillis());
            }
            egg.setGrowMillis(grownMillis);
            if (egg.getGrowProgress() == 1) {
                hatchEgg(simulatorPlayer, incubatorSlot);
            }
        }
    }

    public void giveOfflineEggGrow(AlienSimulatorPlayer simulatorPlayer) {
        long offlineGrowMillis = getOfflineGrowMillis(simulatorPlayer);
        if (offlineGrowMillis <= 0) return;

        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            AlienEgg egg = incubatorSlot.getEgg();
            if (egg == null) continue;

            egg.setGrowMillis(egg.getGrowMillis() + offlineGrowMillis);
            if (egg.getGrowProgress() == 1) {
                hatchEgg(simulatorPlayer, incubatorSlot);
            }
        }
        moveHatchedAliensToFactory(simulatorPlayer);
    }

    /**
     * Grow time the player earned while offline, or zero without the offline egg grow perk.
     */
    public long getOfflineGrowMillis(AlienSimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.hasPerk(OfflineEggGrowDonateProcessor.DONATE_ID)) return 0;

        long offlineMillis = System.currentTimeMillis() - simulatorPlayer.getLastJoinTime();
        if (offlineMillis <= 0) return 0;

        double offlineGrowPercent = eggConfig.get().getOfflineGrowPercent();
        if (offlineGrowPercent <= 0) return 0;

        return (long) (offlineMillis * offlineGrowPercent);
    }

    public void hatchEgg(AlienSimulatorPlayer simulatorPlayer,
                         IncubatorSlot incubatorSlot) {
        AlienEgg egg = incubatorSlot.getEgg();
        Alien alien = createAlien(egg);

        simulatorPlayer.getAutoGrower(incubatorSlot.getWorldId())
                .filter(autoGrower -> autoGrower.isSlotUsed(incubatorSlot.getSlotId(), egg.getId()))
                .ifPresentOrElse(
                        autoGrower -> autoGrower.addUsedSlot(incubatorSlot.getSlotId(), alien.getId()),
                        () -> {
                            SimulatorWorld simulatorWorld = worldService.requireWorld(incubatorSlot.getWorldId());
                            Notification notification = new Notification()
                                    .setMessage(SimulatorI18n.of(
                                            AlienI18n.EGG_HATCHED,
                                            alien.getRarity().getTextColor(),
                                            alien.getDisplayName(),
                                            egg.getRarity().getTextColor(),
                                            egg.getDisplayName(),
                                            simulatorWorld.getDisplayName()
                                    ))
                                    .setStoreInHistory(true);
                            NotificationService.send(simulatorPlayer, notification);
                        }
                );

        incubatorSlot.removeGrowingEgg();
        incubatorSlot.setAlien(alien);
        incubatorService.updateSlots(simulatorPlayer, Set.of(incubatorSlot));

        requirementService.callListeners(
                simulatorPlayer,
                GrowAlienRequirement.class,
                new RequirementListener.Context(Map.of(
                        GrowAlienRequirement.QUANTITY, new BigNumber(1)
                ))
        );
    }

    /**
     * Creates the alien the egg hatches into, with randomly rolled evolutions.
     */
    public Alien createAlien(AlienEgg egg) {
        Alien alien = gameObjectService.create(egg.getAlien());

        if (!egg.getEvolutions().isEmpty()) {
            int evolutionsCount = egg.getEvolutionRange().random();
            var picker = new WeightedRandomPicker<>(egg.getEvolutions(), AlienEvolutionDefinition::getProbability);
            Set<AlienEvolution> evolutions = picker.pick(evolutionsCount).stream()
                    .map(gameObjectService::<AlienEvolutionDefinition, AlienEvolution>create)
                    .collect(Collectors.toSet());
            alien.setEvolutions(evolutions);
        } else {
            alien.setEvolutions(new HashSet<>());
        }

        return alien;
    }

    private Map<String, AlienEggDefinition> buildEggDefinitionsByAlienId() {
        return gameObjectService.getAllDefinitions(AlienEggDefinition.class).stream()
                .collect(Collectors.toUnmodifiableMap(
                        AlienEggDefinition::getAlienId,
                        Function.identity(),
                        (first, _) -> first
                ));
    }

    public boolean isPlacementAllowed(AlienEgg egg, String worldId) {
        return egg != null && egg.isPlacementAllowed(worldId);
    }

    public boolean isPlacementAllowed(Alien alien, String worldId) {
        return alien != null && findEggDefinition(alien).map(egg -> egg.isPlacementAllowed(worldId)).orElse(false);
    }

    public Optional<AlienEggDefinition> findEggDefinition(Alien alien) {
        return findEggDefinition(alien.getName());
    }

    public Optional<AlienEggDefinition> findEggDefinition(String alienName) {
        return Optional.ofNullable(eggDefinitionsByAlienId.get(alienName));
    }

    public List<AlienEgg> filterPlaceableEggs(Collection<AlienEgg> eggs, String worldId) {
        return eggs.stream()
                .filter(egg -> isPlacementAllowed(egg, worldId))
                .collect(Collectors.toList());
    }

    public List<Alien> filterPlaceableAliens(Collection<Alien> aliens, String worldId) {
        return aliens.stream()
                .filter(alien -> isPlacementAllowed(alien, worldId))
                .collect(Collectors.toList());
    }

}
