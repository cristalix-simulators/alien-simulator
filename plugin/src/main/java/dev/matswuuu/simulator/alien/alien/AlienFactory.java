package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.GameObjectService;

import java.util.HashSet;
import java.util.UUID;

public class AlienFactory implements GameObjectFactory<AlienDefinition, Alien> {

    private final GameObjectService gameObjectService;

    public AlienFactory(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    public Class<?> getDefinitionType() {
        return AlienDefinition.class;
    }

    @Override
    public Alien create(AlienDefinition definition) {
        Alien alien = new Alien();
        alien.setId(UUID.randomUUID());
        alien.setName(definition.getName());
        alien.setStats(definition.getStats().random());
        alien.setEvolutions(new HashSet<>());
        normalize(definition, alien);
        return alien;
    }

    @Override
    public void normalize(AlienDefinition definition, Alien alien) {
        if (definition.supports(alien)) {
            alien.setDisplayName(definition.getDisplayName());
            alien.setModelDisplay(definition.getModelDisplay());
            alien.setRarity(definition.getRarity());
            alien.setProductionAmount(definition.getProductionAmount());
            gameObjectService.normalize(alien.getEvolutions());
            definition.getStats().normalize(alien.getStats());
        }
    }

}
