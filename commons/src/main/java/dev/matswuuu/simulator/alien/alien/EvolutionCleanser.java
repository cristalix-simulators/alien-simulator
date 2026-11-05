package dev.matswuuu.simulator.alien.alien;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class EvolutionCleanser implements GameObject, CountableItem {

    public static final String TYPE = "evolution-cleanser";

    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("display")
    private TextureDisplay display;
    @SerializedName("quantity")
    private BigNumber quantity;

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

    @Override
    public BigNumber getQuantity() {
        return quantity;
    }

}