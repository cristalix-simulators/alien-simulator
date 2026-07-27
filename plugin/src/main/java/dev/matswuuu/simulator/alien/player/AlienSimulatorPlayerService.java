package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.config.PlayerConfig;

public class AlienSimulatorPlayerService extends SimulatorPlayerService<AlienSimulatorPlayer> {

    public AlienSimulatorPlayerService(ConfigSupplier<PlayerConfig> playerConfig) {
        super(playerConfig);
    }

}
