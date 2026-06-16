package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlienSimulatorPlayer extends SimulatorPlayer {

    private List<IncubatorSlot> incubatorSlots = new ArrayList<>();

    public AlienSimulatorPlayer(UUID id) {
        super(id);
    }

    @Override
    public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
        AlienSimulatorPlayerDocument document = new AlienSimulatorPlayerDocument();
        document.write(this);
        return document;
    }

}
