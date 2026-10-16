package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Valid
@Data
public class AlienDefinition implements GameObjectDefinition<Alien>, HasRarityDefinition, HasStatsDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private ModelDisplay modelDisplay;
    @NotNull
    private Rarity rarity;
    @NotNull
    private BigNumber productionAmount;
    @NotNull
    private StatRangeSet stats;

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
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public boolean supports(GameObject object) {
        if (object.getClass() != Alien.class) {
            return false;
        }

        Alien alien = (Alien) object;
        return GameObjectDefinition.super.supports(alien);
    }

}
