package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class IncubatorSlot extends Slot {

    private GameEgg egg;
    private Alien alien;

    public IncubatorSlot(String id,
                         String worldId,
                         int index) {
        super(id, worldId, index);
    }

    public void placeGrowingEgg(GameEgg egg) {
        this.egg = egg;
        egg.setGrowMillis(0);
    }

    public void removeGrowingEgg() {
        if (this.egg != null) {
            egg.setGrowMillis(0);
        }
        this.egg = null;
    }

}
