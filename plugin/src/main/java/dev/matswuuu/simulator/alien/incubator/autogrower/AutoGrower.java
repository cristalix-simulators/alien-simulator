package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AutoGrower {

    private final String worldId;
    private List<GameEgg> inputEggs = new ArrayList<>();
    private List<Alien> outputAliens = new ArrayList<>();
    private List<Integer> usedSlots = new ArrayList<>();
    private boolean enabled;

    public AutoGrower(String worldId) {
        this.worldId = worldId;
    }

    public boolean isSlotUsed(int slotId) {
        return usedSlots.contains(slotId);
    }

}
