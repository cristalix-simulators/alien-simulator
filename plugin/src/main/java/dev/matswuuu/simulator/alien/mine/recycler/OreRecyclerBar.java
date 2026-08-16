package dev.matswuuu.simulator.alien.mine.recycler;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.world.DonateButtonData;
import dev.matswuuu.simulator.alien.world.OreRecyclerBarData;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import lombok.Setter;
import org.bukkit.Location;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

@Setter
public class OreRecyclerBar extends WorldVisualObject {

    private final OreRecyclerBarData data;
    private Function<AlienSimulatorPlayer, BigNumber> inputCountProvider;
    private Function<AlienSimulatorPlayer, BigNumber> outputCountProvider;
    private Function<AlienSimulatorPlayer, Duration> totalProcessDurationProvider;
    private Function<AlienSimulatorPlayer, Long> recyclingStartTimeProvider;

    public OreRecyclerBar(Location location) {
        this.data = new OreRecyclerBarData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        OreRecyclerBarData data = this.data.copy();
        data.setInputCount(inputCountProvider.apply((AlienSimulatorPlayer) visualViewer));
        data.setOutputCount(outputCountProvider.apply((AlienSimulatorPlayer) visualViewer));
        data.setTotalProcessDuration(totalProcessDurationProvider.apply((AlienSimulatorPlayer) visualViewer));
        data.setRecyclingStartTime(recyclingStartTimeProvider.apply((AlienSimulatorPlayer) visualViewer));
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

    public void setSize(double[] size) {
        data.setSize(size);
    }

}
