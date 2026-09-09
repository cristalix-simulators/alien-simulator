package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.guide.requirement.GrowAlienRequirement;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.incubator.AutoMergeDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class EggHatchingService {

    private final GameObjectService gameObjectService;
    private final SimulatorWorldService worldService;
    private final IncubatorService incubatorService;
    private final RequirementService requirementService;

    public EggHatchingService(GameObjectService gameObjectService,
                              SimulatorWorldService worldService,
                              IncubatorService incubatorService,
                              RequirementService requirementService) {
        this.gameObjectService = gameObjectService;
        this.worldService = worldService;
        this.incubatorService = incubatorService;
        this.requirementService = requirementService;
    }

    public void hatch() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            checkEggs(simulatorPlayer);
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

    private void checkEggs(AlienSimulatorPlayer simulatorPlayer) {
        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            AlienEgg egg = incubatorSlot.getEgg();
            if (egg == null) continue;

            egg.setGrowMillis(egg.getGrowMillis() + 1000);
            if (egg.getGrowProgress() == 1) {
                hatchEgg(simulatorPlayer, incubatorSlot);
            }
        }
    }

    public void hatchEgg(AlienSimulatorPlayer simulatorPlayer,
                         IncubatorSlot incubatorSlot) {
        AlienEgg egg = incubatorSlot.getEgg();
        Alien alien = gameObjectService.create(egg.getAlien());

        int evolutionsCount = egg.getEvolutionRange().random();
        var picker = new WeightedRandomPicker<>(egg.getEvolutions(), AlienEvolutionDefinition::getProbability);
        Set<AlienEvolution> evolutions = picker.pick(evolutionsCount).stream()
                .map(gameObjectService::<AlienEvolutionDefinition, AlienEvolution>create)
                .collect(Collectors.toSet());
        alien.setEvolutions(evolutions);

        simulatorPlayer.getAutoGrower(incubatorSlot.getWorldId())
                .filter(autoGrower -> autoGrower.isSlotUsed(incubatorSlot.getSlotId(), egg.getId()))
                .ifPresentOrElse(
                        autoGrower -> autoGrower.addUsedSlot(incubatorSlot.getSlotId(), alien.getId()),
                        () -> {
                            SimulatorWorld simulatorWorld = worldService.requireWorld(incubatorSlot.getWorldId());
                            Notification notification = new Notification()
                                    .setMessage("%s%s§r вылупился из %s«%s»§r на локации §a«%s»".formatted(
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
        incubatorService.updateSlots(Set.of(incubatorSlot));

        requirementService.callListeners(simulatorPlayer, GrowAlienRequirement.class, new RequirementListener.Context(
                Map.of(GrowAlienRequirement.QUANTITY, new BigNumber(1))));
    }

}
