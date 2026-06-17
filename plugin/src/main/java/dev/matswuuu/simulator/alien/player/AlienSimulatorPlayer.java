package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlienSimulatorPlayer extends SimulatorPlayer {

    private List<IncubatorSlot> incubatorSlots = new ArrayList<>();
    private List<Alien> aliens = new ArrayList<>();
    private List<GameObject> items = new ArrayList<>();

    public AlienSimulatorPlayer(UUID id) {
        super(id);
    }

    @Override
    public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
        AlienSimulatorPlayerDocument document = new AlienSimulatorPlayerDocument();
        document.write(this);
        return document;
    }

    public void addItem(GameObject item) {
        items.add(item);
    }

    public void removeItem(GameObject item) {
        items.remove(item);
    }

    @SuppressWarnings("unchecked")
    public <T extends GameObject> Optional<T> getItem(UUID itemId) {
        return items.stream()
                .filter(item -> item instanceof IdentifiableGameObject identifiable &&
                        identifiable.getId().equals(itemId))
                .findFirst()
                .map(item -> (T) item);
    }

    public Optional<Alien> getAlien(UUID alienId) {
        return aliens.stream()
                .filter(alien -> alien.getId().equals(alienId))
                .findFirst();
    }

    public Optional<IncubatorSlot> getIncubatorSlot(int slotId) {
        return incubatorSlots.stream()
                .filter(i -> i.getSlotId() == slotId)
                .findFirst();
    }

}
