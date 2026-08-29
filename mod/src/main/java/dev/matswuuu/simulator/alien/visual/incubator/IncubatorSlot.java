package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.util.VisualUtils;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.UUID;

public class IncubatorSlot extends AbstractElement<IncubatorSlot> implements VisualObject {

    private WorldBedrockModel slotModel;
    private WorldCompoundDisplay occupantDisplay;

    @Getter
    private IncubatorSlotData data;

    public IncubatorSlot(IncubatorSlotData data) {
        this.data = data;
        this.slotModel = new WorldBedrockModel(data.getSlotModelDisplay().getPath())
                .setAlign(new V3(0.5, 0.0, 0.5));

        ProgressBar timerBar = timerBar();

        setSize(new V3(1.55, 2, 1.55));
        setOrigin(new V3(0.5, 0, 0.5));
        addChild(slotModel, timerBar);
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
            if (!(occupant instanceof AlienEgg)) {
                timerBar.setEnabled(false);
                return;
            }

            AlienEgg egg = (AlienEgg) occupant;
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

    public void applyData(IncubatorSlotData data) {
        this.data = data;
        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));

        if (slotModel != null) {
            removeChild(slotModel);
        }
        this.slotModel = WorldCompoundDisplay.createModel(data.getSlotModelDisplay());
        addChild(slotModel);

        if (occupantDisplay != null) {
            removeChild(occupantDisplay);
        }

        GameObject occupant = data.getOccupant();
        if (occupant != null) {
            this.occupantDisplay = new WorldCompoundDisplay()
                    .apply(occupant)
                    .setPos(new V3(0, -2, 0));
            addChild(occupantDisplay);
        }
    }

    @Override
    public IncubatorSlot setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getZ()).multiply(16));
        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
