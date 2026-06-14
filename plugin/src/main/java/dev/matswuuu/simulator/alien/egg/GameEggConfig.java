package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Data
public class GameEggConfig implements GameObjectConfig {

    @NotEmpty
    private Set<GameEggDefinition> eggs;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return eggs;
    }

}
