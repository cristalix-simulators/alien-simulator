package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import lombok.Data;

import java.util.Objects;

@Data
public class IncubatorSlot {

    private final String id;
    private final String worldId;
    private final int index;

    private GameEgg egg;
    private long startTime;

    private Alien alien;

    public IncubatorSlot(String id,
                         String worldId,
                         int index) {
        this.id = id;
        this.worldId = worldId;
        this.index = index;
    }

    public static int getSlotId(String worldId, String id, int index) {
        return Objects.hash(worldId, id, index);
    }

    public int getSlotId() {
        return getSlotId(worldId, id, index);
    }

    public boolean isFree() {
        return egg == null && alien == null;
    }

}
