package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.ItemDisplay;
import lombok.Data;

@Data
public class OrePickaxe implements GameObject {

    public static final String TYPE = "ore-pickaxe";

    private String name;
    private String displayName;
    private ItemDisplay itemDisplay;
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
    public ItemDisplay getItemDisplay() {
        return itemDisplay;
    }

}
