package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.TextureDisplay;
import lombok.Data;

@Data
public class Evolite implements GameObject {

    public static final String TYPE = "evolite";

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay textureDisplay;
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
    public TextureDisplay getTextureDisplay() {
        return textureDisplay;
    }

}
