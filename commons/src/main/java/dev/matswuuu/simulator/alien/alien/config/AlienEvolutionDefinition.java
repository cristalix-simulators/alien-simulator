package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AlienEvolutionDefinition implements GameObjectDefinition<AlienEvolution>, HasRarityDefinition, HasStatsDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotNull
    private StatRangeSet stats;
    @NotNull
    private Rarity rarity;

    @Min(0)
    private double probability;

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
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarityDefinition.super.getExtraDescription());
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

}
