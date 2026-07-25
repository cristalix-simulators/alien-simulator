package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

@Data
public class OrePickaxe implements GameObject {

    public static final String TYPE = "ore-pickaxe";

    private String name;
    private String displayName;
    private ItemDisplay display;
    private int radius;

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
        return display;
    }

}
