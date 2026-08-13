package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FactorySlot extends Slot {

    private Alien alien;

    public FactorySlot(String id, String worldId, int index) {
        super(id, worldId, index);
    }

}
