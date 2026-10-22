package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.alien.incubator.AutoIncubatorMenuCategory;
import dev.matswuuu.simulator.game.GameObject;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenAutoGrowerMenuPayload {

    public static final String INPUT_EGGS_CATEGORY = AutoIncubatorMenuCategory.INPUT_EGGS;
    public static final String OUTPUT_ALIENS_CATEGORY = AutoIncubatorMenuCategory.OUTPUT_ALIENS;
    public static final String PLAYER_EGGS_CATEGORY = AutoIncubatorMenuCategory.PLAYER_EGGS;

    private String worldId;
    private int incubatorSlots;
    private int maximumInputEggs;

    private boolean enabled;
    private boolean available;
    private boolean autoMergeAvailable;
    private int growingEggs;

    private Map<String, Integer> offset;
    private Map<String, Integer> totalCount;
    private Map<String, List<? extends GameObject>> items;

    public OpenAutoGrowerMenuPayload(String worldId, int maximumInputEggs, boolean available, boolean autoMergeAvailable) {
        this.worldId = worldId;
        this.maximumInputEggs = maximumInputEggs;
        this.available = available;
        this.autoMergeAvailable = autoMergeAvailable;
    }

    public OpenAutoGrowerMenuPayload(String worldId, String category, int offset) {
        this.worldId = worldId;
        this.offset = new HashMap<>();
        this.offset.put(category, offset);
    }

    public OpenAutoGrowerMenuPayload(String worldId,
                                     Map<String, Integer> totalCount,
                                     Map<String, List<? extends GameObject>> items) {
        this.worldId = worldId;
        this.totalCount = totalCount;
        this.items = items;
    }

}
