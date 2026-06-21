package dev.matswuuu.simulator.alien.player.persistence;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.autogrower.persistent.AutoGrowerDocument;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.persistent.IncubatorSlotDocument;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class AlienSimulatorPlayerDocument extends SimulatorPlayerDocument<AlienSimulatorPlayer> {

    private List<IncubatorSlotDocument> incubatorSlots = new ArrayList<>();
    private List<AutoGrowerDocument> autoGrowers = new ArrayList<>();
    private List<AlienDocument> aliens = new ArrayList<>();
    private List<GameObjectDocument<GameObject>> items = new ArrayList<>();

    @Override
    protected AlienSimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

    @Override
    public void write(AlienSimulatorPlayer player) {
        super.write(player);
        setIncubatorSlots(player.getIncubatorSlots().values().stream()
                .map(IncubatorSlotDocument::from)
                .toList());
        setAutoGrowers(player.getAutoGrowers().values().stream()
                .map(AutoGrowerDocument::from)
                .toList());

        AlienPlayerInventory playerInventory = player.getInventory();
        setAliens(playerInventory.getAliens().stream()
                .map(GameObjectDocument::<Alien, AlienDocument>from)
                .toList());
        setItems(playerInventory.getItems().stream()
                .map(GameObjectDocument::<GameObject, GameObjectDocument<GameObject>>from)
                .toList());
    }

    @Override
    public AlienSimulatorPlayer read() {
        AlienSimulatorPlayer player = super.read();
        player.setIncubatorSlots(getIncubatorSlots().stream()
                .map(IncubatorSlotDocument::to)
                .collect(Collectors.toMap(IncubatorSlot::getSlotId, slot -> slot)));
        player.setAutoGrowers(getAutoGrowers().stream()
                .map(AutoGrowerDocument::to)
                .collect(Collectors.toMap(AutoGrower::getWorldId, autoGrower -> autoGrower)));
        AlienPlayerInventory playerInventory = player.getInventory();
        playerInventory.setAliens(getAliens().stream()
                .map(AlienDocument::to)
                .collect(Collectors.toList()));
        playerInventory.setItems(getItems().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toList()));
        return player;
    }

}
