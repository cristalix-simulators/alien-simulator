package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public class AlienSimulatorPlayerFactory extends SimulatorPlayerFactory {

    @Override
    public Class<? extends SimulatorPlayerDocument<?>> getDocumentClass() {
        return AlienSimulatorPlayerDocument.class;
    }

    @Override
    public SimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

}
