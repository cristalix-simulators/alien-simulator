package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AlienEvolutionDefinition implements GameObjectDefinition<AlienEvolution> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotNull
    private StatRangeSet stats;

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

}
