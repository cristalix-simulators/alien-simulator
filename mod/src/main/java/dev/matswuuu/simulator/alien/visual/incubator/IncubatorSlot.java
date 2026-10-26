package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class IncubatorSlot extends AbstractElement<IncubatorSlot> implements VisualObject {

    private final Text tierText;
    private final ProgressBar timerBar;

    private WorldBedrockModel slotModel;
    private WorldCompoundDisplay occupantDisplay;

    @Getter
    private IncubatorSlotData data;

    private UUID trackedEggId;
    private long growStartTime;

    public IncubatorSlot(IncubatorSlotData data) {
        this.data = data;
        this.slotModel = new WorldBedrockModel(data.getSlotModelDisplay().getPath())
                .setAlign(new V3(0.5, 0.0, 0.5));

        this.tierText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(0.48)
                .setOrigin(new V3(0.5, 0.5, 0.5));
        VisualUtils.registerRotation(tierText);

        this.timerBar = timerBar();

        setOrigin(new V3(0.5, 0, 0.5));
        addChild(slotModel, timerBar, tierText);
        updateTierText();
    }

    private ProgressBar timerBar() {
        ProgressBar timerBar = new ProgressBar()
                .setWorldRenderDistance(6)
                .setCarveSize(0.5)
                .setSize(new V3(28, 4))
                .setOrigin(new V3(0.5, 0, 0.5));
        VisualUtils.registerRotation(timerBar);

        timerBar.getBar()
                .setPosZ(-0.02);
        timerBar.getTextElement()
                .setScale(0.16)
                .setPosZ(-0.04);
        timerBar.registerEvent(PreTickEvent.class, event -> updateTimerBar());
        return timerBar;
    }

    private void updateTimerBar() {
        boolean wasEnabled = timerBar.isEnabled();

        if (trackedEggId == null) {
            timerBar.setEnabled(false);
            if (wasEnabled) {
                updateSize();
            }
            return;
        }

        AlienEgg egg = (AlienEgg) data.getOccupant();
        double progress = egg.getGrowProgress(growStartTime);

        timerBar.setProgressInstant(progress);
        long millisLeft = (egg.getGrowEndTime(growStartTime) - System.currentTimeMillis());
        timerBar.setText(millisLeft <= 0 ? "" : TimeUtils.formatDuration(TimeUnit.MILLISECONDS, millisLeft));

        MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();
        double renderDistance = timerBar.getWorldRenderDistance();
        boolean far = getPos().squaredDistance(playerPos) >= renderDistance * renderDistance;
        timerBar.setEnabled((progress > 0 && progress < 1) && !far);

        if (wasEnabled != timerBar.isEnabled()) {
            updateSize();
        }
    }

    private void updateSize() {
        GameObject occupant = data.getOccupant();
        if (occupant != null) {
            Display display = occupant.getDisplay();
            if (occupantDisplay != null) {
                removeChild(occupantDisplay);
            }

            this.occupantDisplay = new WorldCompoundDisplay()
                    .apply(occupant)
                    .setPos(new V3(0, -2, 0));
            addChild(occupantDisplay);

            double progressY = timerBar.isEnabled() ? 0.5 : 0;

            if (display instanceof ModelDisplay) {
                ModelDisplay modelDisplay = (ModelDisplay) display;
                double[] modelSize = modelDisplay.getSize();
                double modelY = modelSize.length > 1 ? modelSize[1] : 1;
                setSize(new V3(1.55, progressY + modelY, 1.55));
            } else {
                setSize(new V3(1.55, 1 + progressY, 1.55));
            }
        } else {
            setSize(new V3(1.55, 1, 1.55));
            if (occupantDisplay != null) {
                removeChild(occupantDisplay);
            }
        }
    }

    @Override
    public UUID getObjectId() {
        return data.getId();
    }

    public void applyData(IncubatorSlotData data) {
        this.data = data;
        setPos(MessageUtils.from(data.getPos()));
        setRotation(MessageUtils.from(data.getRotation()));

        GameObject freshOccupant = data.getOccupant();
        if (freshOccupant instanceof AlienEgg) {
            AlienEgg freshEgg = (AlienEgg) freshOccupant;
            trackedEggId = freshEgg.getId();
            growStartTime = freshEgg.getGrowStartTime();
        } else {
            trackedEggId = null;
            growStartTime = 0;
        }

        if (slotModel != null) {
            removeChild(slotModel);
        }
        this.slotModel = WorldCompoundDisplay.createModel(data.getSlotModelDisplay());
        addChild(slotModel);

        setTierHighlightColor(Palette.WHITE);
        updateTierText();
        updateTimerBar();
        updateSize();
    }

    private void updateTierText() {
        GameObject occupant = data.getOccupant();
        if (occupant instanceof Alien) {
            Alien alien = (Alien) occupant;
            int tier = alien.getTier();
            try {
                tierText.setValue(NumberUtils.toRoman(tier));
            } catch (IllegalArgumentException e) {
                tierText.setValue("");
            }
        } else {
            tierText.setValue("");
        }
    }

    public void setTierHighlightColor(Color color) {
        tierText.setColor(color);
    }

    @Override
    public IncubatorSlot setSize(V3 size) {
        tierText.setPos(new V3(0, -(size.getY() * 16 + 8), 0));
        timerBar.setPos(new V3(0, -(size.getY() * 16) + 1, 0));
        setRenderSize(new V3(size.getX(), size.getY(), size.getZ()).multiply(16));
        return super.setSize(size);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
