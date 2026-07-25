package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

@Data
public class RawOreItem implements GameObject {

    public static final String TYPE = "raw-ore-item";

    private String name;
    private String displayName;
    private String description;
    private ModelDisplay modelDisplay;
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
        return modelDisplay;
    }

}
