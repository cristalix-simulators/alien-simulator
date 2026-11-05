package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("categories")
    private Set<String> categories;
    @SerializedName("slotDisplayName")
    private String slotDisplayName;
    @SerializedName("worldId")
    private String worldId;
    @SerializedName("slotId")
    private int slotId;

    @SerializedName("offset")
    private Map<String, Integer> offset;

    @SerializedName("totalCount")
    private Map<String, Integer> totalCount;
    @SerializedName("items")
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
