package dev.matswuuu.simulator.alien.incubator.autoincubator;

import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Opens the auto incubator slot menu and carries its lazily loaded items. Item categories are listed in
 * {@link dev.matswuuu.simulator.alien.incubator.AutoIncubatorMenuCategory}.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenAutoIncubatorMenuPayload {

    private int slotId;
    private String slotDisplayName;
    private boolean available;
    private int requiredRebirth;
    /** Maximum eggs the slot stores, including the one currently growing. */
    private int eggsLimit;
    private int aliensLimit;

    private Map<String, Integer> offset;
    private Map<String, Integer> totalCount;
    private Map<String, List<? extends GameObject>> items;

    public OpenAutoIncubatorMenuPayload(int slotId,
                                        String slotDisplayName,
                                        boolean available,
                                        int requiredRebirth,
                                        int eggsLimit,
                                        int aliensLimit) {
        this.slotId = slotId;
        this.slotDisplayName = slotDisplayName;
        this.available = available;
        this.requiredRebirth = requiredRebirth;
        this.eggsLimit = eggsLimit;
        this.aliensLimit = aliensLimit;
    }

    public OpenAutoIncubatorMenuPayload(int slotId, String category, int offset) {
        this.slotId = slotId;
        this.offset = new HashMap<>();
        this.offset.put(category, offset);
    }

    public OpenAutoIncubatorMenuPayload(int slotId,
                                        Map<String, Integer> totalCount,
                                        Map<String, List<? extends GameObject>> items) {
        this.slotId = slotId;
        this.totalCount = totalCount;
        this.items = items;
    }

}
