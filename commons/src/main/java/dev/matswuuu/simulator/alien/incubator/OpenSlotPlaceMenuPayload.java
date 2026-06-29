package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Set;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenSlotPlaceMenuPayload {

    private Set<String> categories;
    private String slotDisplayName;
    private int slotId;

    private Map<String, Integer> offset;

    private Map<String, Integer> totalCount;
    private Map<String, List<? extends GameObject>> items;

    public OpenSlotPlaceMenuPayload(Set<String> categories, String slotDisplayName, int slotId) {
        this.categories = categories;
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
    }

    public OpenSlotPlaceMenuPayload(Map<String, Integer> offset) {
        this.offset = offset;
    }

}
