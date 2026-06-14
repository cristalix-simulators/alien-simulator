package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.TextureDisplay;
import lombok.Data;

@Data
public class GameEgg implements GameObject {

    public static final String TYPE = "egg";

    private String name;
    private String displayName;
    private String description;
    private ModelDisplay modelDisplay;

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
    public ModelDisplay getModelDisplay() {
        return modelDisplay;
    }

}
