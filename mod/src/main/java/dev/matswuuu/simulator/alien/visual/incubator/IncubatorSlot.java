package dev.matswuuu.simulator.alien.visual.incubator;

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
import lombok.Getter;

import java.util.UUID;

public class IncubatorSlot extends Container implements VisualObject {

    @Getter
    private final IncubatorSlotData data;
    private final WorldBedrockModel slotModel;
    private final ProgressBar timerBar;
    private VerticalLayout hoverLayout;
    private final VerticalLayout infoElement;
    private WorldBedrockModel occupantModel;

    public IncubatorSlot(IncubatorSlotData data) {
        this.data = data;
        this.slotModel = new WorldBedrockModel(data.getSlotModelDisplay().getPath())
                .setAlign(new V3(0.5, 0.0, 0.5));
        this.timerBar = timerBar();
        this.infoElement = infoElement();

        setSize(new V3(16, 16, 16));
        setOrigin(new V3(0.5, 0, 0.5));
        addChild(slotModel, infoElement);
    }

    private VerticalLayout infoElement() {
        this.hoverLayout = new VerticalLayout()
                .setCarveSize(1)
                .setOutline(4)
                .setInset(2)
                .setSpacing(2)
                .setOriginAndAlign(Relative.CENTER)
                .setColor(Palette.WORLD_GREY);
        hoverLayout.addChild(new Text("SHIFT + \uE3FF Убрать").setScale(0.16).setPosZ(-0.02));
        hoverLayout.addChild(new Text("\uE3FF Открыть").setScale(0.16).setPosZ(-0.02));

        VerticalLayout infoElement = new VerticalLayout()
                .setSpacing(2)
                .setOrigin(new V3(0.5, 1.2, 0.5))
                .setAlign(new V3(0.5, -1, 0.5))
                .addChild(hoverLayout, timerBar());
        VisualUtils.registerRotation(infoElement);

        return infoElement;
    }

    private ProgressBar timerBar() {
        ProgressBar timerBar = new ProgressBar()
                .setAutoTextOnTimer(true)
                .setWorldRenderDistance(6)
                .setCarveSize(0.5)
                .setTimer(10_000)
                .setSize(new V3(28, 4));
        timerBar.getBar()
                .setPosZ(-0.02);
        timerBar.getTextElement()
                .setScale(0.16)
                .setPosZ(-0.04);
        timerBar.registerEvent(PreTickEvent.class, event -> {
            MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();
            double renderDistance = timerBar.getWorldRenderDistance();
            boolean far = pos.squaredDistance(playerPos) >= renderDistance * renderDistance;
            timerBar.setEnabled(timerBar.getTimerEnd() > System.currentTimeMillis() && !far);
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
            addChild(occupantModel);
            updateModel(occupantModel, occupantModelDisplay);
        } else if (occupantModel != null) {
            removeChild(occupantModel);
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
