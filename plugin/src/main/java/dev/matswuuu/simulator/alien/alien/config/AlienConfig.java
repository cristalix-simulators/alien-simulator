package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Data
public class AlienConfig implements GameObjectConfig {

//    @Min(1)
//    private int aliensInventoryLimit;
//    @Min(1)
//    private int autoGrowerAliensLimit;
//    @NotEmpty
    private Set<AlienDefinition> aliens;
    @NotEmpty
    private Set<AlienEvolutionDefinition> evolutions;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        List<GameObjectDefinition<?>> definitions = new ArrayList<>();
//        definitions.addAll(aliens);
        definitions.addAll(evolutions);
        return definitions;
    }

}
