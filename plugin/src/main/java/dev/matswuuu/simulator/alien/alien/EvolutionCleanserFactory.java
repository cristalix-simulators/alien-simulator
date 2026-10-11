package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.EvolutionCleanserDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class EvolutionCleanserFactory implements GameObjectFactory<EvolutionCleanserDefinition, EvolutionCleanser> {

    @Override
    public Class<?> getDefinitionType() {
        return EvolutionCleanserDefinition.class;
    }

    @Override
    public EvolutionCleanser create(EvolutionCleanserDefinition definition) {
        EvolutionCleanser evolutionCleanser = new EvolutionCleanser();
        evolutionCleanser.setName(definition.getName());
        evolutionCleanser.setQuantity(new BigNumber());
        normalize(definition, evolutionCleanser);
        return evolutionCleanser;
    }

    @Override
    public void normalize(EvolutionCleanserDefinition definition, EvolutionCleanser evolutionCleanser) {
        if (definition.supports(evolutionCleanser)) {
            evolutionCleanser.setDisplayName(definition.getDisplayName());
            evolutionCleanser.setDescription(definition.getDescription());
            evolutionCleanser.setDisplay(definition.getTextureDisplay());
        }
    }

}