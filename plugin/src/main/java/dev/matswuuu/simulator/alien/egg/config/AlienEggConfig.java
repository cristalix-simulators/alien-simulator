package dev.matswuuu.simulator.alien.egg.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class AlienEggConfig implements GameObjectConfig {

    @NotEmpty
    private Set<AlienEggDefinition> eggs;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return eggs;
    }

}
