package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlienSimulatorPlayer extends SimulatorPlayer {

    private Map<Integer, IncubatorSlot> incubatorSlots = new HashMap<>();
    private Map<String, AutoGrower> autoGrowers = new HashMap<>();
    private AlienPlayerInventory inventory = new AlienPlayerInventory();

    public AlienSimulatorPlayer(UUID id) {
        super(id);
    }

    @Override
    public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
        AlienSimulatorPlayerDocument document = new AlienSimulatorPlayerDocument();
        document.write(this);
        return document;
    }

    public Optional<IncubatorSlot> getIncubatorSlot(int slotId) {
        return Optional.ofNullable(incubatorSlots.get(slotId));
    }

    public Set<IncubatorSlot> getIncubatorSlots(String worldId) {
        return incubatorSlots.values().stream()
                .filter(incubatorSlot -> incubatorSlot.getWorldId().equals(worldId))
                .collect(Collectors.toSet());
    }

    public Optional<AutoGrower> getAutoGrower(String worldId) {
        return Optional.ofNullable(autoGrowers.get(worldId));
    }

}
