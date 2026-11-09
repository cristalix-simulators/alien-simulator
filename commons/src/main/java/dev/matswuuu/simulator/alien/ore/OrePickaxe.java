package dev.matswuuu.simulator.alien.ore;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

@Data
public class OrePickaxe implements GameObject {

    public static final String TYPE = "ore-pickaxe";

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("display")
    private ItemDisplay display;
    @SerializedName("radius")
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
        return description;
    }

    @Override
    public Display getDisplay() {
        return display;
    }

}
