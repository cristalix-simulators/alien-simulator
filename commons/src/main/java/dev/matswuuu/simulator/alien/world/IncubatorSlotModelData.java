package dev.matswuuu.simulator.alien.world;

import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class IncubatorSlotModelData implements VisualObjectData {

    public static final String TYPE = "incubator";

    private UUID id;
    private ModelDisplay modelDisplay;
    private double[] pos;
    private double[] rotation;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

}
