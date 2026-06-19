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

    private String slotDisplayName;
    private int slotId;

    private Map<String, Integer> offset;

    private Map<String, Integer> totalCount;
    private Map<String, List<? extends GameObject>> items;

    public OpenSlotPlaceMenuPayload(String slotDisplayName, int slotId) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
    }

    public OpenSlotPlaceMenuPayload(Map<String, Integer> offset) {
        this.offset = offset;
    }

}
