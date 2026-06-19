package dev.matswuuu.simulator.alien.world;

import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObjectData;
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

    private ModelDisplay occupantModelDisplay;
    private long timerStart;
    private long timerEnd;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

}
