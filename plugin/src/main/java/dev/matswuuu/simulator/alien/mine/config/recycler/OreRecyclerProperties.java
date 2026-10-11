package dev.matswuuu.simulator.alien.mine.config.recycler;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class OreRecyclerProperties {

    @NotEmpty
    private Set<OreRecyclerRecipe> recipes;
    @NotEmpty
    private Set<OreRecyclerBarDefinition> bars;
    @Min(0)
    private double afkSpeedMultiplier;

}
