package dev.matswuuu.simulator.alien.world;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.time.Duration;
import java.util.UUID;

@Data
public class OreRecyclerBarData implements VisualObjectData {

    public static final String TYPE = "ore-recycler-bar";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key = TYPE;
    @SerializedName("size")
    private double[] size;
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation;

    @SerializedName("inputCount")
    private BigNumber inputCount;
    @SerializedName("totalProcessDuration")
    private Duration totalProcessDuration;
    @SerializedName("recyclingStartTime")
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
