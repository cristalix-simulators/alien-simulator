package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class AlienConfig implements GameObjectConfig {

    @NotEmpty
    private Set<AlienEvolutionDefinition> evolutions;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return evolutions;
    }

}
