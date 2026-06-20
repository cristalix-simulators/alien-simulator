package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.config.AutoGrowerConfig;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public class AutoGrowerService {

    private final ConfigSupplier<AutoGrowerConfig> autoGrowerConfig;

    public AutoGrowerService(ConfigSupplier<AutoGrowerConfig> autoGrowerConfig) {
        this.autoGrowerConfig = autoGrowerConfig;
    }

    public int getInputEggsLimit() {
        return autoGrowerConfig.get().getInputEggsLimit();
    }

    private Optional<GameEgg> getFreeEgg(List<GameEgg> eggs) {
        return eggs.stream()
                .filter(GameEgg::isFree)
                .findFirst();
    }

    public void process() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            process(simulatorPlayer);
        }
    }

    private void process(AlienSimulatorPlayer simulatorPlayer) {
        for (AutoGrower autoGrower : simulatorPlayer.getAutoGrowers().values()) {
            process(simulatorPlayer, autoGrower);
        }
    }

    private void process(AlienSimulatorPlayer simulatorPlayer, AutoGrower autoGrower) {
        String worldId = autoGrower.getWorldId();
        List<GameEgg> inputEggs = autoGrower.getInputEggs();

        Set<IncubatorSlot> incubatorSlots = simulatorPlayer.getIncubatorSlots(worldId);
        for (IncubatorSlot incubatorSlot : incubatorSlots) {
            GameEgg currentEgg = incubatorSlot.getEgg();
            if (currentEgg == null) {
                Optional<GameEgg> freeEgg = getFreeEgg(inputEggs);
                freeEgg.ifPresent(incubatorSlot::setEgg);
                continue;
            }

            Alien alien = incubatorSlot.getAlien();
            if (alien != null) {
                if (autoGrower.isSlotUsed(incubatorSlot.getSlotId())) {
                    autoGrower.getOutputAliens().add(alien);
                    incubatorSlot.setAlien(null);
                }
            }
        }
    }

    public void enableAutoGrower(AlienSimulatorPlayer simulatorPlayer,
                                 AutoGrower autoGrower,
                                 boolean enabled) {
        autoGrower.setEnabled(enabled);
    }

}
