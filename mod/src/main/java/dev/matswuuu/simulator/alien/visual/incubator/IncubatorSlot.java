package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.util.VisualUtils;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

import java.util.UUID;

public class IncubatorSlot extends Container implements VisualObject {

    private final WorldBedrockModel slotModel;
    private final VerticalLayout hoverLayout;
    private WorldBedrockModel occupantModel;

    @Getter
    private IncubatorSlotData data;

    public IncubatorSlot(IncubatorSlotData data) {
        this.data = data;
        this.slotModel = new WorldBedrockModel(data.getSlotModelDisplay().getPath())
                .setAlign(new V3(0.5, 0.0, 0.5));
        this.hoverLayout = infoElement();

        ProgressBar timerBar = timerBar();

        setSize(new V3(16, 16, 16));
        setOrigin(new V3(0.5, 0, 0.5));
        addChild(slotModel, hoverLayout, timerBar);
    }

    private VerticalLayout infoElement() {
        VerticalLayout hoverLayout = new VerticalLayout()
                .setInset(2)
                .setSpacing(2)
                .setCarveSize(1)
                .setOrigin(new V3(0.5, 0.5, 0.5))
                .setAlign(new V3(0.5, -1.2, 0.5))
                .setColor(Palette.WORLD_GREY);
        VisualUtils.registerRotation(hoverLayout);
        hoverLayout.addChild(new Text("\uE3FF Открыть").setScale(0.16).setPosZ(-0.02));
        return hoverLayout;
    }

    private ProgressBar timerBar() {
        ProgressBar timerBar = new ProgressBar()
                .setWorldRenderDistance(6)
                .setCarveSize(0.5)
                .setSize(new V3(28, 4))
                .setOrigin(new V3(0.5, 0.5, 0.5))
                .setAlign(new V3(0.5, -1.7, 0.5));
        VisualUtils.registerRotation(timerBar);

        timerBar.getBar()
                .setPosZ(-0.02);
        timerBar.getTextElement()
                .setScale(0.16)
                .setPosZ(-0.04);
        timerBar.registerEvent(PreTickEvent.class, event -> {
            long startTime = data.getTimerStart();
            long endTime = data.getTimerEnd();
            double progress = GameEgg.getGrowProgress(startTime, endTime);

            timerBar.setProgressInstant(progress);
            long secondsLeft = (endTime - System.currentTimeMillis()) / 1000;
            timerBar.setText(secondsLeft <= 0 ? "" : Enginex.formatSeconds((int) secondsLeft));

            MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();
            double renderDistance = timerBar.getWorldRenderDistance();
            boolean far = pos.squaredDistance(playerPos) >= renderDistance * renderDistance;
            timerBar.setEnabled((progress > 0 && progress < 1) && !far);
        });
        return timerBar;
    }

    @Override
    public UUID getObjectId() {
        return data.getId();
    }

    @Override
    public Container setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getX()));
        return super.setSize(size);
    }

    public void applyData(IncubatorSlotData data) {
        this.data = data;
        updateModel(slotModel, data.getSlotModelDisplay());
        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));

        if (occupantModel != null) {
            removeChild(occupantModel);
        }

        ModelDisplay occupantModelDisplay = data.getOccupantModelDisplay();
        if (occupantModelDisplay != null) {
            this.occupantModel = new WorldBedrockModel(occupantModelDisplay.getPath())
                    .setAlign(new V3(0.5, 0.0, 0.5));
            addChild(occupantModel);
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
        hoverLayout.setEnabled(hovered);
    }

}
