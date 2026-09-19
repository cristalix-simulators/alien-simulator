package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

@Data
public class MineRefresher implements GameObject, CountableItem {

    public static final String TYPE = "mine-refresher";

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay display;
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