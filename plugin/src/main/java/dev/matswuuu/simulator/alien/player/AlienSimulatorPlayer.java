package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public class AlienSimulatorPlayer extends SimulatorPlayer {

    public AlienSimulatorPlayer(UUID id) {
        super(id);
    }

    @Override
    public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
        AlienSimulatorPlayerDocument document = new AlienSimulatorPlayerDocument();
        return document;
    }

}
