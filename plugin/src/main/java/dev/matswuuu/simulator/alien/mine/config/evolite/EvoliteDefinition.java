package dev.matswuuu.simulator.alien.mine.config.evolite;

import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class EvoliteDefinition implements GameObjectDefinition<Evolite>, HasRarityDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextureDisplay textureDisplay;
    @NotNull
    private Rarity rarity;
    @Min(0)
    private double increaseProbability;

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
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarityDefinition.super.getExtraDescription());
        return extraDescription;
    }

    @Override
    public Display getDisplay() {
        return textureDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

}
