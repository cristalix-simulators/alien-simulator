package dev.matswuuu.simulator.alien.incubator.controlpanel;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ControlPanelMenuPayload {

    public static final String OPEN_CONTROL_PANEL_MENU = "sim:op-ctrl-panel";
    public static final String REQUEST_CONTROL_PANEL_MENU = "sim:req-ctrl-panel";
    public static final String RESPONSE_CONTROL_PANEL_MENU = "sim:res-ctrl-panel";

    @SerializedName("worlds")
    private List<WorldData> worlds;

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("offset")
    private int offset;
    @SerializedName("totalCount")
    private int totalCount;
    @SerializedName("slots")
    private List<SlotData> slots;

    public ControlPanelMenuPayload(List<WorldData> worlds) {
        this.worlds = worlds;
    }

    public ControlPanelMenuPayload(String worldId, int offset) {
        this.worldId = worldId;
        this.offset = offset;
    }

    public ControlPanelMenuPayload(String worldId, int totalCount, List<SlotData> slots) {
        this.worldId = worldId;
        this.totalCount = totalCount;
        this.slots = slots;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class WorldData {

        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("description")
        private String description;
        @SerializedName("previewTexture")
        private TextureDisplay previewTexture;
        @SerializedName("available")
        private boolean available;
        @SerializedName("occupiedSlots")
        private int occupiedSlots;
        @SerializedName("totalSlots")
        private int totalSlots;
        @SerializedName("productionPerSecond")
        private String productionPerSecond;
        // 1 = improved since previous stats, -1 = worsened, 0 = same or unknown.
        @SerializedName("productionTrend")
        private int productionTrend;

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class SlotData {

        @SerializedName("slotId")
        private int slotId;
        @SerializedName("index")
        private int index;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("available")
        private boolean available;
        @SerializedName("factorySlot")
        private boolean factorySlot;
        @SerializedName("free")
        private boolean free;
        @SerializedName("occupant")
        private GameObject occupant;
        @SerializedName("productionPerSecond")
        private String productionPerSecond;
        // 1 = improved since previous stats, -1 = worsened, 0 = same or unknown.
        @SerializedName("productionTrend")
        private int productionTrend;

    }

}
