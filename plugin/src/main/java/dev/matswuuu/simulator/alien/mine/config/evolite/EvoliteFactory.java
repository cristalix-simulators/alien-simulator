package dev.matswuuu.simulator.alien.mine.config.evolite;

import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class EvoliteFactory implements GameObjectFactory<EvoliteDefinition, Evolite> {

    @Override
    public Class<?> getDefinitionType() {
        return EvoliteDefinition.class;
    }

    @Override
    public Evolite create(EvoliteDefinition definition) {
        Evolite evolite = new Evolite();
        evolite.setName(definition.getName());
        evolite.setQuantity(new BigNumber(1));
        normalize(definition, evolite);
        return evolite;
    }

    @Override
    public void normalize(EvoliteDefinition definition, Evolite evolite) {
        if (definition.supports(evolite)) {
            evolite.setDisplayName(definition.getDisplayName());
            evolite.setDescription(definition.getDescription());
            evolite.setDisplay(definition.getTextureDisplay());
            evolite.setRarity(definition.getRarity());
            evolite.setIncreaseProbability(definition.getIncreaseProbability());
        }
    }

}
