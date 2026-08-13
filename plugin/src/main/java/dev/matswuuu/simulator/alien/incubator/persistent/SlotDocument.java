package dev.matswuuu.simulator.alien.incubator.persistent;

import dev.matswuuu.simulator.alien.incubator.Slot;
import lombok.Data;

@Data
public abstract class SlotDocument {

    private String id;
    private String worldId;
    private int index;

    protected void writeBase(Slot slot) {
        setId(slot.getId());
        setWorldId(slot.getWorldId());
        setIndex(slot.getIndex());
    }

}
