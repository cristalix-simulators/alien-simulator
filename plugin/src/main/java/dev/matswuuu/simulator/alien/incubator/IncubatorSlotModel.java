package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.awt.image.PackedColorModel;

public class IncubatorSlotModel extends WorldVisualObject {

    private final IncubatorSlotData data;

    public IncubatorSlotModel(Location location) {
        this.data = new IncubatorSlotData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(SimulatorPlayer simulatorPlayer) {
        return data;
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        data.setPos(MessageUtils.toArray(location));
    }

    public void setLocationAndRotation(Location location) {
        setLocation(location);
        setRotation(location.getYaw(), location.getPitch());
    }

    public void setRotation(double[] rotation) {
        data.setRotation(rotation);
    }

    public void setRotation(float yaw, float pitch) {
        setRotation(new double[] {
                normalizeRotation(pitch),
                normalizeRotation(yaw),
                0
        });
    }

    private double normalizeRotation(float rotation) {
        double normalized = rotation % 360;
        return normalized < 0 ? normalized + 360 : normalized;
    }

    public void setModelDisplay(ModelDisplay modelDisplay) {
        data.setSlotModelDisplay(modelDisplay);
    }

    public void setSlotId(int slotId) {
        data.setSlotId(slotId);
    }

    public void setOccupantModelDisplay(ModelDisplay occupantModelDisplay) {
        data.setOccupantModelDisplay(occupantModelDisplay);
    }

    public void setTimer(long startTime, long endTime) {
        data.setTimerStart(startTime);
        data.setTimerEnd(endTime);
    }

}
