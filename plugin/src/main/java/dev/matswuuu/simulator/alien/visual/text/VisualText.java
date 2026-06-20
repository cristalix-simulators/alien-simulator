package dev.matswuuu.simulator.alien.visual.text;

import dev.matswuuu.simulator.alien.world.WorldTextData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

public class VisualText extends WorldVisualObject {

    private final WorldTextData data;

    public VisualText(Location location) {
        this.data = new WorldTextData();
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

    public void setText(String text) {
        data.setText(text);
    }

    public void setScale(double scale) {
        data.setScale(scale);
    }

}
