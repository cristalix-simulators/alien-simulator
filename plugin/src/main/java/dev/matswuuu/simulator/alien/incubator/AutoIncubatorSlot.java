package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Self-contained incubator slot that grows aliens on its own: it takes the next egg from
 * {@link #inputEggs}, grows it in place, stores the hatched alien in {@link #outputAliens}
 * and repeats. Unlike the auto grower it never touches other slots.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AutoIncubatorSlot extends Slot {

    private List<AlienEgg> inputEggs = new ArrayList<>();
    private AlienEgg egg;
    private List<Alien> outputAliens = new ArrayList<>();

    public AutoIncubatorSlot(String id, String worldId, int index) {
        super(id, worldId, index);
    }

    public void placeGrowingEgg(AlienEgg egg) {
        this.egg = egg;
        egg.setGrowMillis(0);
    }

    public void removeGrowingEgg() {
        if (this.egg != null) {
            egg.setGrowMillis(0);
        }
        this.egg = null;
    }

    public int getStoredEggsCount() {
        return inputEggs.size() + (egg == null ? 0 : 1);
    }

    public Optional<AlienEgg> getInputEgg(UUID eggId) {
        return inputEggs.stream()
                .filter(inputEgg -> inputEgg.getId().equals(eggId))
                .findFirst();
    }

    public Optional<Alien> getOutputAlien(UUID alienId) {
        return outputAliens.stream()
                .filter(alien -> alien.getId().equals(alienId))
                .findFirst();
    }

}
