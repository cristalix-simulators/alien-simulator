package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import lombok.Setter;
import org.bukkit.Location;

import java.util.function.Function;
import java.util.function.Predicate;

@Setter
public class IncubatorSlotModel extends WorldVisualObject {

    private final IncubatorSlotData data;
    private Function<AlienSimulatorPlayer, GameObject> occupantProvider;
    private Predicate<AlienSimulatorPlayer> availableProvider;

    public IncubatorSlotModel(Location location) {
        this.data = new IncubatorSlotData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        AlienSimulatorPlayer player = (AlienSimulatorPlayer) visualViewer;
        IncubatorSlotData data = this.data.copy();
        data.setOccupant(occupantProvider.apply(player));
        data.setAvailable(availableProvider.test(player));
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

    public void setDisplayName(String displayName) {
        data.setDisplayName(displayName);
    }

    public void setSlotType(IncubatorSlotData.SlotType slotType) {
        data.setSlotType(slotType);
    }

    public void setMaxTier(int maxTier) {
        data.setMaxTier(maxTier);
    }

}
