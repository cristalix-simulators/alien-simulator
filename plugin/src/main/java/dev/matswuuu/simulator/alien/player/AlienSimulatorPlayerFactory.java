package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.game.resource.GameResourceService;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public class AlienSimulatorPlayerFactory extends SimulatorPlayerFactory<AlienSimulatorPlayer> {

    @Override
    public Class<? extends SimulatorPlayerDocument<AlienSimulatorPlayer>> getDocumentClass() {
        return AlienSimulatorPlayerDocument.class;
    }

    @Override
    public AlienSimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

}
