package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.EvolutionSelectorDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class EvolutionSelectorFactory implements GameObjectFactory<EvolutionSelectorDefinition, EvolutionSelector> {

    @Override
    public Class<?> getDefinitionType() {
        return EvolutionSelectorDefinition.class;
    }

    @Override
    public EvolutionSelector create(EvolutionSelectorDefinition definition) {
        EvolutionSelector evolutionSelector = new EvolutionSelector();
        evolutionSelector.setName(definition.getName());
        evolutionSelector.setQuantity(new BigNumber());
        normalize(definition, evolutionSelector);
        return evolutionSelector;
    }

    @Override
    public void normalize(EvolutionSelectorDefinition definition, EvolutionSelector evolutionSelector) {
        if (definition.supports(evolutionSelector)) {
            evolutionSelector.setDisplayName(definition.getDisplayName());
            evolutionSelector.setDescription(definition.getDescription());
            evolutionSelector.setDisplay(definition.getTextureDisplay());
        }
    }

}