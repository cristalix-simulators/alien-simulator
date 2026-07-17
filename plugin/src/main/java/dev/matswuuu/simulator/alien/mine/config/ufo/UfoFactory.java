package dev.matswuuu.simulator.alien.mine.config.ufo;

import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.game.GameObjectFactory;

public class UfoFactory implements GameObjectFactory<UfoDefinition, Ufo> {

    @Override
    public Class<?> getDefinitionType() {
        return UfoDefinition.class;
    }

    @Override
    public Ufo create(UfoDefinition definition) {
        Ufo ufo = new Ufo();
        ufo.setName(definition.getName());
        normalize(definition, ufo);
        return ufo;
    }

    @Override
    public void normalize(UfoDefinition definition, Ufo ufo) {
        if (definition.supports(ufo)) {
            ufo.setDisplayName(definition.getDisplayName());
        }
    }

}
