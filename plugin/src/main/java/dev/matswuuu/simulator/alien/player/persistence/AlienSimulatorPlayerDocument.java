package dev.matswuuu.simulator.alien.player.persistence;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public class AlienSimulatorPlayerDocument extends SimulatorPlayerDocument<AlienSimulatorPlayer> {

    @Override
    protected AlienSimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

}
