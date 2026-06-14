package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class IncubatorSlot extends WorldBedrockModel implements VisualObject {

    private final UUID objectId;

    public IncubatorSlot(IncubatorSlotData data) {
        super(data.getModelDisplay().getPath());
        this.objectId = data.getId();
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    public void applyData(IncubatorSlotData data) {
        ModelDisplay modelDisplay = data.getModelDisplay();
        setModelPath(modelDisplay.getPath());

        if (modelDisplay.getTexturePath() != null) {
            setTexture(modelDisplay.getTexturePath());
        }
        if (modelDisplay.getAnimation() != null) {
            setAnimation(modelDisplay.getAnimation());
        }
        if (modelDisplay.getScale() > 0) {
            setScale(new V3(modelDisplay.getScale(), modelDisplay.getScale(), modelDisplay.getScale()));
        }

        V3 pos = MessageUtils.from(data.getPos());
        if (modelDisplay.getPos() != null) {
            pos = add(pos, modelDisplay.getPos());
        }
        setPos(pos);

        V3 rotation = MessageUtils.from(data.getRotation());
        if (modelDisplay.getRotation() != null) {
            rotation = add(rotation, modelDisplay.getRotation());
        }
        setRotation(rotation);
    }

    private V3 add(V3 base, double[] values) {
        return base.add(values[0], values[1], values[2]);
    }

}
