package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import lombok.Data;

import java.util.*;

@Data
public class AutoGrower {

    public static final String DONATE_ID = "auto-grower";

    private final String worldId;
    private List<AlienEgg> inputEggs = new ArrayList<>();
    private List<Alien> outputAliens = new ArrayList<>();
    private Map<Integer, UUID> usedSlots = new HashMap<>();
    private boolean enabled = true;
    private boolean autoMerge = false;

    public AutoGrower(String worldId) {
        this.worldId = worldId;
    }

    public boolean isSlotUsed(int slotId, UUID occupantId) {
        return occupantId.equals(usedSlots.get(slotId));
    }

    public boolean isSlotTracked(int slotId) {
        return usedSlots.containsKey(slotId);
    }

    public void addUsedSlot(int slotId, UUID occupantId) {
        usedSlots.put(slotId, occupantId);
    }

    public void removeUsedSlot(Integer slotId) {
        usedSlots.remove(slotId);
    }

    public Optional<AlienEgg> getInputEgg(UUID eggId) {
        return inputEggs.stream()
                .filter(egg -> egg.getId().equals(eggId))
                .findFirst();
    }

}
