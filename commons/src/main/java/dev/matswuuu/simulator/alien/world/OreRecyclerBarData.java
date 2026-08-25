package dev.matswuuu.simulator.alien.world;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Data
public class OreRecyclerBarData implements VisualObjectData {

    public static final String TYPE = "ore-recycler-bar";

    private UUID id;
    private String key = TYPE;
    private double[] size;
    private double[] pos;
    private double[] rotation;

    private BigNumber inputCount;
    private BigNumber outputCount;
    private Duration totalProcessDuration;
    private long recyclingStartTime;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }

    public OreRecyclerBarData copy() {
        OreRecyclerBarData data = new OreRecyclerBarData();
        data.setId(getId());
        data.setKey(getKey());
        data.setSize(getSize());
        data.setPos(getPos());
        data.setRotation(getRotation());
        return data;
    }

}
