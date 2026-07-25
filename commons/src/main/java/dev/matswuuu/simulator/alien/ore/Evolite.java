package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class Evolite implements GameObject {

    public static final String TYPE = "evolite";

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay display;
    private double increaseProbability;
    private BigNumber amount;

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
        return description;
    }

    @Override
    public Display getDisplay() {
        return display;
    }

}
