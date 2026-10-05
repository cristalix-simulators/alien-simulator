package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.incubator.AutoMergeDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.config.AutoGrowerConfig;
import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class AutoGrowerService {

    private final SimulatorWorldService worldService;
    private final GameObjectService gameObjectService;
    private final EggHatchingService eggHatchingService;
    private final IncubatorService incubatorService;
    private final AlienService alienService;
    private final ConfigSupplier<AutoGrowerConfig> autoGrowerConfig;

    public AutoGrowerService(SimulatorWorldService worldService,
                             GameObjectService gameObjectService,
                             EggHatchingService eggHatchingService,
                             IncubatorService incubatorService,
                             AlienService alienService,
                             ConfigSupplier<AutoGrowerConfig> autoGrowerConfig) {
        this.worldService = worldService;
        this.gameObjectService = gameObjectService;
        this.eggHatchingService = eggHatchingService;
        this.incubatorService = incubatorService;
        this.alienService = alienService;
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
        List<AlienEgg> inputEggs = autoGrower.getInputEggs();

        Set<IncubatorSlot> incubatorSlots = simulatorPlayer.getAvailableIncubatorSlots(worldId);
        for (IncubatorSlot incubatorSlot : incubatorSlots) {
            int slotId = incubatorSlot.getSlotId();

            Alien alien = incubatorSlot.getAlien();
            if (alien != null) {
                if (autoGrower.isSlotUsed(slotId, alien.getId())) {
                    autoGrower.removeUsedSlot(slotId);
                    autoGrower.getOutputAliens().add(alien);
                    incubatorSlot.setAlien(null);
                    incubatorService.updateSlots(simulatorPlayer, Set.of(incubatorSlot));
                } else if (autoGrower.isSlotTracked(slotId)) {
                    autoGrower.removeUsedSlot(slotId);
                }
                continue;
            }

            AlienEgg currentEgg = incubatorSlot.getEgg();
            if (currentEgg != null) {
                if (autoGrower.isSlotTracked(slotId) && !autoGrower.isSlotUsed(slotId, currentEgg.getId())) {
                    autoGrower.removeUsedSlot(slotId);
                }
                continue;
            }

            if (!inputEggs.isEmpty()) {
                AlienEgg egg = pollPlaceableEgg(inputEggs, worldId);
                if (egg == null) break;

                autoGrower.addUsedSlot(slotId, egg.getId());
                incubatorSlot.placeGrowingEgg(egg);
                incubatorService.updateSlots(simulatorPlayer, Set.of(incubatorSlot));
            }
        }

        if (isAutoMergeAvailable(simulatorPlayer)
                && autoGrower.isAutoMerge()
                && simulatorPlayer.<AlienPlayerSettings>getSettings().isEnableAutoMerge()) {
            mergeOutputAliens(autoGrower);
        }
    }

    private AlienEgg pollPlaceableEgg(List<AlienEgg> inputEggs, String worldId) {
        for (int i = 0; i < inputEggs.size(); i++) {
            AlienEgg egg = inputEggs.get(i);
            if (!eggHatchingService.isPlacementAllowed(egg, worldId)) continue;

            inputEggs.remove(i);
            return egg;
        }
        return null;
    }

    private void mergeOutputAliens(AutoGrower autoGrower) {
        List<Alien> outputAliens = autoGrower.getOutputAliens();
        boolean merged;
        do {
            merged = false;
            for (int i = 0; i < outputAliens.size(); i++) {
                Alien first = outputAliens.get(i);
                for (int j = i + 1; j < outputAliens.size(); j++) {
                    Alien second = outputAliens.get(j);
                    Alien mergedAlien = alienService.mergeAliens(first, second);
                    if (mergedAlien == null) continue;

                    outputAliens.remove(j);
                    outputAliens.remove(i);
                    outputAliens.add(mergedAlien);
                    merged = true;
                    break;
                }
                if (merged) break;
            }
        } while (merged);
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

    public boolean isAutoMergeAvailable(AlienSimulatorPlayer simulatorPlayer) {
        return simulatorPlayer.getPurchasedDonate().containsKey(AutoMergeDonateProcessor.DONATE_ID);
    }

    public void enableAutoGrower(AutoGrower autoGrower, boolean enabled) {
        autoGrower.setEnabled(enabled);
    }

    public void enableAutoMerge(AutoGrower autoGrower, boolean enabled) {
        autoGrower.setAutoMerge(enabled);
    }

}
