package dev.matswuuu.simulator.alien.visual.tutorial;

import dev.matswuuu.simulator.alien.world.TutorialButtonData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.util.function.Consumer;

public class TutorialButton extends WorldVisualObject {

    private final TutorialButtonData data;
    private Consumer<SimulatorPlayer> onClick = _ -> {};

    public TutorialButton(Location location) {
        this.data = new TutorialButtonData();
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

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void setOnClick(Consumer<T> onClick) {
        this.onClick = simulatorPlayer -> onClick.accept((T) simulatorPlayer);
    }

    public void click(SimulatorPlayer simulatorPlayer) {
        onClick.accept(simulatorPlayer);
    }

}
