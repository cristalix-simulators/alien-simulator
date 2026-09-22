package dev.matswuuu.simulator.alien.incubator.controlpanel;

import dev.matswuuu.simulator.alien.AlienChannel;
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

    private List<WorldData> worlds;

    private String worldId;
    private int offset;
    private int totalCount;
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

        private String id;
        private String displayName;
        private String description;
        private TextureDisplay previewTexture;
        private boolean available;
        private int occupiedSlots;
        private int totalSlots;
        private String productionPerSecond;
        // 1 = improved since previous stats, -1 = worsened, 0 = same or unknown.
        private int productionTrend;

    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class SlotData {

        private int slotId;
        private int index;
        private String displayName;
        private boolean available;
        private boolean factorySlot;
        private boolean free;
        private GameObject occupant;
        private String productionPerSecond;
        // 1 = improved since previous stats, -1 = worsened, 0 = same or unknown.
        private int productionTrend;

    }

}
