package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.util.VisualUtils;
import dev.matswuuu.simulator.alien.visual.HoverBox;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.UUID;

public class IncubatorSlot extends HoverBox implements VisualObject {

    private final WorldBedrockModel slotModel;
    private WorldBedrockModel occupantModel;

    @Getter
    private IncubatorSlotData data;

    public IncubatorSlot(IncubatorSlotData data) {
        this.data = data;
        this.slotModel = new WorldBedrockModel(data.getSlotModelDisplay().getPath())
                .setAlign(new V3(0.5, 0.0, 0.5));

        ProgressBar timerBar = timerBar();

        setSizeRender(new V3(1.55, 2, 1.55));
        setColor(Palette.RED_28);
        addChild(slotModel, timerBar);

        registerEvent(PreTickEvent.class, event -> {
            GameObject occupant = data.getOccupant();
            if (occupant == null) {
                setLabel("\uE3FF Открыть");
            }
        });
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
            GameObject occupant = data.getOccupant();
            if (!(occupant instanceof GameEgg)) {
                timerBar.setEnabled(false);
                return;
            }

            GameEgg egg = (GameEgg) occupant;
            double progress = egg.getGrowProgress();

            timerBar.setProgressInstant(progress);
            long secondsLeft = (egg.getGrowEndTime() - System.currentTimeMillis()) / 1000;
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

//    @Override
//    public HoverBox setSize(V3 size) {
//        setRenderSize(new V3(size.getX(), size.getY(), size.getX()));
//        return super.setSize(size);
//    }

    public void applyData(IncubatorSlotData data) {
        this.data = data;
        updateModel(slotModel, data.getSlotModelDisplay());
        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));

        if (occupantModel != null) {
            removeChild(occupantModel);
        }

        GameObject occupant = data.getOccupant();
        if (occupant != null) {
            ModelDisplay occupantModelDisplay = (ModelDisplay) occupant.getDisplay();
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

}
