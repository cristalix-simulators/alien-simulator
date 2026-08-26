package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.time.Duration;

@Data
public class Ufo implements GameObject {

    public static final String TYPE = "ufo";

    private String name;
    private String displayName;
    private ModelDisplay modelDisplay;
    private int bagCapacity;
    private Duration miningSpeed;
    private double movementSpeed;
    private float width = 0.6F;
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
