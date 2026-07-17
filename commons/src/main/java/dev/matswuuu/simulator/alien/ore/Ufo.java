package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import lombok.Data;

@Data
public class Ufo implements GameObject {

    public static final String TYPE = "ufo";

    private String name;
    private String displayName;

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

}
