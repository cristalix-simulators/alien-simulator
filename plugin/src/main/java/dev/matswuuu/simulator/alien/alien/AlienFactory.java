package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;

import java.util.UUID;

public class AlienFactory implements GameObjectFactory<AlienDefinition, Alien> {

    @Override
    public Class<?> getDefinitionType() {
        return AlienDefinition.class;
    }

    @Override
    public Alien create(AlienDefinition definition) {
        Alien alien = new Alien();
        alien.setId(UUID.randomUUID());
        alien.setName(definition.getName());
        alien.setDisplayName(definition.getDisplayName());
        alien.setRarity(definition.getRarity());
        alien.setStats(definition.getStats().random());
        return alien;
    }

    @Override
    public void normalize(AlienDefinition definition, Alien alien) {
        if (definition.supports(alien)) {
            alien.setDisplayName(definition.getDisplayName());
            alien.setRarity(definition.getRarity());
            definition.getStats().normalize(alien.getStats());
        }
    }

}
