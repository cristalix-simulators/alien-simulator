package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;

import java.util.UUID;

public class AlienEvolutionFactory implements GameObjectFactory<AlienEvolutionDefinition, AlienEvolution> {

    @Override
    public Class<?> getDefinitionType() {
        return AlienEvolutionDefinition.class;
    }

    @Override
    public AlienEvolution create(AlienEvolutionDefinition definition) {
        AlienEvolution evolution = new AlienEvolution();
        evolution.setId(UUID.randomUUID());
        evolution.setName(definition.getName());
        evolution.setDisplayName(definition.getDisplayName());
        evolution.setStats(definition.getStats().random());
        return evolution;
    }

    @Override
    public void normalize(AlienEvolutionDefinition definition, AlienEvolution evolution) {
        if (definition.supports(evolution)) {
            evolution.setDisplayName(definition.getDisplayName());
            definition.getStats().normalize(evolution.getStats());
        }
    }

}
