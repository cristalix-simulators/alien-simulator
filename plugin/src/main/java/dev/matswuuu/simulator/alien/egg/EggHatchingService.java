package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public class EggHatchingService {

    private final GameObjectService gameObjectService;
    private final IncubatorService incubatorService;

    public EggHatchingService(GameObjectService gameObjectService,
                              IncubatorService incubatorService) {
        this.gameObjectService = gameObjectService;
        this.incubatorService = incubatorService;
    }

    public void hatch() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            checkEggs(simulatorPlayer);
        }
    }

    private void checkEggs(AlienSimulatorPlayer simulatorPlayer) {
        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            GameEgg egg = incubatorSlot.getEgg();
            if (egg == null) continue;

            egg.setGrowMillis(egg.getGrowMillis() + 1000);
            if (egg.getGrowProgress() == 1) {
                hatchEgg(simulatorPlayer, incubatorSlot);
            }
        }
    }

    public void hatchEgg(AlienSimulatorPlayer simulatorPlayer,
                         IncubatorSlot incubatorSlot) {
        GameEgg egg = incubatorSlot.getEgg();
        Alien alien = gameObjectService.create(egg.getAlien());

        simulatorPlayer.getAutoGrower(incubatorSlot.getWorldId())
                .filter(autoGrower -> autoGrower.isSlotUsed(incubatorSlot.getSlotId(), egg.getId()))
                .ifPresent(autoGrower -> autoGrower.addUsedSlot(incubatorSlot.getSlotId(), alien.getId()));

        incubatorSlot.removeGrowingEgg();
        incubatorSlot.setAlien(alien);
        incubatorService.initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
    }

}
