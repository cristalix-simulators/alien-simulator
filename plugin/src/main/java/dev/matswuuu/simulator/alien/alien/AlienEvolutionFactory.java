package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.stat.StatService;

import java.util.UUID;

public class AlienEvolutionFactory implements GameObjectFactory<AlienEvolutionDefinition, AlienEvolution> {

    private final StatService statService;

    public AlienEvolutionFactory(StatService statService) {
        this.statService = statService;
    }

    @Override
    public Class<?> getDefinitionType() {
        return AlienEvolutionDefinition.class;
    }

    @Override
    public AlienEvolution create(AlienEvolutionDefinition definition) {
        AlienEvolution evolution = new AlienEvolution();
        evolution.setId(UUID.randomUUID());
        evolution.setName(definition.getName());
        evolution.setStats(definition.getStats().random());
        normalize(definition, evolution);
        return evolution;
    }

    @Override
    public void normalize(AlienEvolutionDefinition definition, AlienEvolution evolution) {
        if (definition.supports(evolution)) {
            evolution.setDisplayName(definition.getDisplayName());
            evolution.setRarity(definition.getRarity());
            // No StatRangeSet#normalize: an evolution inherited through a tier-up is scaled past the
            // range it was rolled from, and clamping it here undid that bonus on the next load. See
            // AlienFactory#normalize.
            statService.enrich(evolution);
        }
    }

}
