package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.world.IncubatorSlotModelData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.entity.Entity;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class IncubatorSlot extends Container implements VisualObject {

    private final UUID objectId;
    private final WorldBedrockModel slotModel;
    private final VerticalLayout infoElement;
    private WorldBedrockModel occupantModel;

    public IncubatorSlot(IncubatorSlotModelData data) {
        this.objectId = data.getId();
        this.slotModel = new WorldBedrockModel(data.getSlotModelDisplay().getPath())
                .setAlign(new V3(0.5, 0.0, 0.5));
        this.infoElement = infoElement();

        setSize(new V3(16, 16, 16));
        setOrigin(new V3(0.5, 0, 0.5));
        addChild(slotModel, infoElement);
    }

    private VerticalLayout infoElement() {
        VerticalLayout infoElement = new VerticalLayout()
                .setColor(Palette.WORLD_GRAY)
                .setOrigin(new V3(0.5, 0.5, 0.5))
                .setAlign(new V3(0.5, -2, 0.5));
        infoElement.registerEvent(PreTransformEvent.class, event -> {
            Entity renderViewEntity = Enginex.getMinecraft().getRenderViewEntity();
            MutableV3 rotation = new MutableV3(
                    -renderViewEntity.getPrevRotationPitch(),
                    renderViewEntity.getPrevRotationYaw()
            );
            if (Enginex.getGameSettings().isPlayerInThirdPersonView()) {
                rotation.add(0, 180, 0).multiply(-1, 1, 1);
            }
            infoElement.setRotation(new V3(rotation));
        });

        infoElement.addChild(new CarvedRectangle().setSize(new V3(16, 16)));

        return infoElement;
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public Container setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getX()));
        return super.setSize(size);
    }

    public void applyData(IncubatorSlotModelData data) {
        updateModel(slotModel, data.getSlotModelDisplay());
        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));

        ModelDisplay occupantModelDisplay = data.getOccupantModelDisplay();
        if (occupantModelDisplay != null) {
            if (occupantModel != null) {
                removeChild(occupantModel);
            }
            this.occupantModel = new WorldBedrockModel(occupantModelDisplay.getPath())
                    .setAlign(new V3(0.5, 0.0, 0.5));
            updateModel(occupantModel, occupantModelDisplay);
        }
    }

    private void updateModel(WorldBedrockModel bedrockModel,
                             ModelDisplay modelDisplay) {
        if (modelDisplay.getPath() != null) {
            bedrockModel.setModelPath(modelDisplay.getPath());
        }
        if (modelDisplay.getTexturePath() != null) {
            bedrockModel.setTexture(modelDisplay.getTexturePath());
        }
        if (modelDisplay.getAnimation() != null) {
            bedrockModel.setAnimation(modelDisplay.getAnimation());
        }
        if (modelDisplay.getScale() > 0) {
            bedrockModel.setScale(new V3(modelDisplay.getScale(), modelDisplay.getScale(), modelDisplay.getScale()));
        }
        if (modelDisplay.getPos() != null) {
            bedrockModel.setPos(MessageUtils.from(modelDisplay.getPos()));
        }
        if (modelDisplay.getRotation() != null) {
            bedrockModel.setRotation(MessageUtils.from(modelDisplay.getRotation()));
        }
    }

    public void setPlayerHovered(boolean hovered) {
        infoElement.setEnabled(hovered);
    }

}
