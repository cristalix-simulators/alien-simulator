package dev.matswuuu.simulator.alien.player.persistence;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = true)
public class AlienSimulatorPlayerDocument extends SimulatorPlayerDocument<AlienSimulatorPlayer> {

    @Override
    protected AlienSimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

    @Override
    public void write(AlienSimulatorPlayer player) {
        super.write(player);
    }

    @Override
    public AlienSimulatorPlayer read() {
        AlienSimulatorPlayer player = super.read();
        return player;
    }

}
