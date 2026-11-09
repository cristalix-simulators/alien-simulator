package dev.matswuuu.simulator.alien.ore;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.time.Duration;

@Data
public class Ufo implements GameObject {

    public static final String TYPE = "ufo";

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("modelDisplay")
    private ModelDisplay modelDisplay;
    @SerializedName("bagCapacity")
    private int bagCapacity;
    @SerializedName("miningSpeed")
    private Duration miningSpeed;
    @SerializedName("movementSpeed")
    private double movementSpeed;
    @SerializedName("width")
    private float width = 0.6F;
    @SerializedName("height")
    private float height = 1.9F;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return "";
    }

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

}
