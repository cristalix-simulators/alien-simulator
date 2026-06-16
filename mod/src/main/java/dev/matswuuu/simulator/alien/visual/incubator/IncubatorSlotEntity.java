package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;

import java.util.UUID;

public class IncubatorSlotEntity extends WorldBedrockModel implements VisualObject {

    public IncubatorSlotEntity(String modelPath) {
        super(modelPath);
    }

    @Override
    public UUID getObjectId() {
        return null;
    }

}
