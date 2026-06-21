package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.config.AutoGrowerConfig;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class AutoGrowerService {

    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final IncubatorService incubatorService;
    private final ConfigSupplier<AutoGrowerConfig> autoGrowerConfig;

    public AutoGrowerService(SimulatorWorldService worldService,
                             GameObjectService gameObjectService,
                             IncubatorService incubatorService,
                             ConfigSupplier<AutoGrowerConfig> autoGrowerConfig) {
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.incubatorService = incubatorService;
        this.autoGrowerConfig = autoGrowerConfig;
    }

    public int getInputEggsLimit() {
        return autoGrowerConfig.get().getInputEggsLimit();
    }

    public void process() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            process(simulatorPlayer);
        }
    }

    private void process(AlienSimulatorPlayer simulatorPlayer) {
        if (!isAutoGrowerAvailable(simulatorPlayer)) return;
        for (AutoGrower autoGrower : simulatorPlayer.getAutoGrowers().values()) {
            process(simulatorPlayer, autoGrower);
        }
    }

    private void process(AlienSimulatorPlayer simulatorPlayer, AutoGrower autoGrower) {
        if (!autoGrower.isEnabled()) return;

        String worldId = autoGrower.getWorldId();
        List<GameEgg> inputEggs = autoGrower.getInputEggs();

        Set<IncubatorSlot> incubatorSlots = simulatorPlayer.getIncubatorSlots(worldId);
        for (IncubatorSlot incubatorSlot : incubatorSlots) {
            int slotId = incubatorSlot.getSlotId();

            Alien alien = incubatorSlot.getAlien();
            if (alien != null) {
                if (autoGrower.isSlotUsed(slotId, alien.getId())) {
                    autoGrower.removeUsedSlot(slotId);
                    autoGrower.getOutputAliens().add(alien);
                    incubatorSlot.setAlien(null);
                    incubatorService.initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
                } else if (autoGrower.isSlotTracked(slotId)) {
                    autoGrower.removeUsedSlot(slotId);
                }
                continue;
            }

            GameEgg currentEgg = incubatorSlot.getEgg();
            if (currentEgg != null) {
                if (autoGrower.isSlotTracked(slotId) && !autoGrower.isSlotUsed(slotId, currentEgg.getId())) {
                    autoGrower.removeUsedSlot(slotId);
                }
                continue;
            }

            if (!inputEggs.isEmpty()) {
                GameEgg egg = inputEggs.removeFirst();
                autoGrower.addUsedSlot(slotId, egg.getId());
                incubatorSlot.placeGrowingEgg(egg);
                incubatorService.initializeSlots(simulatorPlayer, Set.of(incubatorSlot));
            }
        }
    }

    public void initializeAutoGrowers(AlienSimulatorPlayer simulatorPlayer) {
        Map<String, AutoGrower> playerGrowers = simulatorPlayer.getAutoGrowers();
        for (SimulatorWorld simulatorWorld : worldService.getWorlds()) {
            String worldId = simulatorWorld.getId();
            AutoGrower autoGrower = playerGrowers.computeIfAbsent(worldId, AutoGrower::new);
            gameObjectService.normalize(autoGrower.getInputEggs());
            gameObjectService.normalize(autoGrower.getOutputAliens());
        }
    }

    public boolean isAutoGrowerAvailable(AlienSimulatorPlayer simulatorPlayer) {
        return simulatorPlayer.getPurchasedDonate().containsKey(AutoGrower.DONATE_ID);
    }

    public void enableAutoGrower(AlienSimulatorPlayer simulatorPlayer,
                                 AutoGrower autoGrower,
                                 boolean enabled) {
        autoGrower.setEnabled(enabled);
    }

}
