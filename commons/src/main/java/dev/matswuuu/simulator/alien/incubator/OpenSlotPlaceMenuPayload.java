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
    private String worldId;
    private int slotId;

    private Map<String, Integer> offset;

    private Map<String, Integer> totalCount;
    private Map<String, List<? extends GameObject>> items;

    public OpenSlotPlaceMenuPayload(Set<String> categories,
                                    String slotDisplayName,
                                    String worldId,
                                    int slotId) {
        this.categories = categories;
        this.slotDisplayName = slotDisplayName;
        this.worldId = worldId;
        this.slotId = slotId;
    }

    public OpenSlotPlaceMenuPayload(String worldId, Map<String, Integer> offset) {
        this.worldId = worldId;
        this.offset = offset;
    }

}
