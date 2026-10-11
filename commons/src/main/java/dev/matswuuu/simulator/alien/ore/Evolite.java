package dev.matswuuu.simulator.alien.ore;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class Evolite implements GameObject, HasRarity, CountableItem {

    public static final String TYPE = "evolite";

    private String name;
    private String displayName;
    private String description;
    private TextureDisplay display;
    private Rarity rarity;
    private double increaseProbability;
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
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarity.super.getExtraDescription());
        return extraDescription;
    }

    @Override
    public Display getDisplay() {
        return display;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public BigNumber getQuantity() {
        return quantity;
    }

}
