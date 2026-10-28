package dev.matswuuu.simulator.alien.world;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class IncubatorSlotData implements VisualObjectData {

    public static final String TYPE = "incubator";

    private UUID id;
    private int slotId;
    private ModelDisplay slotModelDisplay;
    private double[] pos;
    private double[] rotation;
    private String displayName;

    private GameObject occupant;
    private boolean available;
    private SlotType slotType;
    private int maxTier;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }

    public IncubatorSlotData copy() {
        IncubatorSlotData data = new IncubatorSlotData();
        data.setId(getId());
        data.setSlotId(getSlotId());
        data.setSlotModelDisplay(getSlotModelDisplay());
        data.setPos(getPos());
        data.setRotation(getRotation());
        data.setDisplayName(getDisplayName());
        data.setSlotType(getSlotType());
        data.setMaxTier(getMaxTier());
        return data;
    }

    public enum SlotType {
        INCUBATOR,
        INCUBATOR_AUTO,
        FACTORY
    }

}
