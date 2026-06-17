package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenSlotPlaceMenuPayload {

    private String worldName;
    private int slotIndex;
    private int slotId;

    private Map<String, Integer> offset;

    private Map<String, Integer> totalCount;
    private Map<String, List<GameObject>> items;

    public OpenSlotPlaceMenuPayload(String worldName, int slotIndex, int slotId) {
        this.worldName = worldName;
        this.slotIndex = slotIndex;
        this.slotId = slotId;
    }

    public OpenSlotPlaceMenuPayload(Map<String, Integer> offset) {
        this.offset = offset;
    }

}
