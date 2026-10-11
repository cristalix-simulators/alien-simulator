package dev.matswuuu.simulator.alien.egg.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class AlienEggConfig implements GameObjectConfig {

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private double offlineGrowPercent;

    @NotEmpty
    private Set<AlienEggDefinition> eggs;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return eggs;
    }

}
