package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import lombok.Data;

@Data
public class IncubatorSlot {

    private final String id;
    private final String worldId;
    private final int index;

    private long startTime;
    private GameEgg egg;

    // TODO: Add current alien

    public IncubatorSlot(String id,
                         String worldId,
                         int index) {
        this.id = id;
        this.worldId = worldId;
        this.index = index;
    }

    public boolean isFree() {
        return egg == null;
    }

}
