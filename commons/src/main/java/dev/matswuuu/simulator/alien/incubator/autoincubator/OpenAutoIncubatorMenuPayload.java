package dev.matswuuu.simulator.alien.incubator.autoincubator;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.requirement.RequirementData;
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

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("slotDisplayName")
    private String slotDisplayName;
    @SerializedName("available")
    private boolean available;
    /** Requirements that unlock the slot, with the player's progress on each. */
    @SerializedName("requirements")
    private List<RequirementData> requirements;
    /** Maximum eggs the slot stores, including the one currently growing. */
    @SerializedName("eggsLimit")
    private int eggsLimit;
    @SerializedName("aliensLimit")
    private int aliensLimit;

    @SerializedName("offset")
    private Map<String, Integer> offset;
    @SerializedName("totalCount")
    private Map<String, Integer> totalCount;
    @SerializedName("items")
    private Map<String, List<? extends GameObject>> items;

    public OpenAutoIncubatorMenuPayload(int slotId,
                                        String slotDisplayName,
                                        boolean available,
                                        List<RequirementData> requirements,
                                        int eggsLimit,
                                        int aliensLimit) {
        this.slotId = slotId;
        this.slotDisplayName = slotDisplayName;
        this.available = available;
        this.requirements = requirements;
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
