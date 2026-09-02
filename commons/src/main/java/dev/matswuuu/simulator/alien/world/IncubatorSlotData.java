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
    private boolean factorySlot;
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

}
