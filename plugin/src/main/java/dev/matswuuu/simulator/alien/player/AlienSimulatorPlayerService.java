package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.config.PlayerConfig;

public class AlienSimulatorPlayerService extends SimulatorPlayerService<AlienSimulatorPlayer> {

    public AlienSimulatorPlayerService(DonateService donateService,
                                       ConfigSupplier<PlayerConfig> playerConfig) {
        super(donateService, playerConfig);
    }

}
