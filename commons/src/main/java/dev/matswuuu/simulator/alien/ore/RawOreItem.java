package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class RawOreItem implements GameObject, CountableItem {

    public static final String TYPE = "raw-ore-item";

    private String name;
    private String displayName;
    private String description;
    private ModelDisplay modelDisplay;
    private double recycleProbability;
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
    public List<String> getExtraDescription() {
        return Collections.singletonList(
                SimulatorI18n.of(AlienI18n.ORE_RECYCLE_CHANCE, NumberUtils.formatPercent(recycleProbability))
        );
    }

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

    @Override
    public BigNumber getQuantity() {
        return quantity;
    }

}
