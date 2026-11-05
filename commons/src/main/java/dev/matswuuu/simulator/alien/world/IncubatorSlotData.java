package dev.matswuuu.simulator.alien.world;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class IncubatorSlotData implements VisualObjectData {

    public static final String TYPE = "incubator";

    @SerializedName("id")
    private UUID id;
    @SerializedName("slotId")
    private int slotId;
    @SerializedName("slotModelDisplay")
    private ModelDisplay slotModelDisplay;
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation;
    @SerializedName("displayName")
    private String displayName;

    @SerializedName("occupant")
    private GameObject occupant;
    @SerializedName("available")
    private boolean available;
    @SerializedName("slotType")
    private SlotType slotType;
    @SerializedName("maxTier")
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
        @SerializedName("INCUBATOR")
        INCUBATOR,
        @SerializedName("INCUBATOR_AUTO")
        INCUBATOR_AUTO,
        @SerializedName("FACTORY")
        FACTORY
    }

}
