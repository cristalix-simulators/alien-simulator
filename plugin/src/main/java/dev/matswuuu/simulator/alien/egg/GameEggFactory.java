package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.alien.egg.config.GameEggDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.GameObjectService;

import java.util.UUID;

public class GameEggFactory implements GameObjectFactory<GameEggDefinition, GameEgg> {

    private final GameObjectService gameObjectService;

    public GameEggFactory(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
    }

    @Override
    public Class<?> getDefinitionType() {
        return GameEggDefinition.class;
    }

    @Override
    public GameEgg create(GameEggDefinition definition) {
        GameEgg gameEgg = new GameEgg();
        gameEgg.setId(UUID.randomUUID());
        gameEgg.setName(definition.getName());
        gameEgg.setDisplayName(definition.getDisplayName());
        gameEgg.setDescription(definition.getDescription());
        gameEgg.setModelDisplay(definition.getModelDisplay());
        gameEgg.setRarity(definition.getRarity());
        gameEgg.setGrowDuration(definition.getGrowDuration());
        gameEgg.setStats(definition.getStatsRange());
        return gameEgg;
    }

    @Override
    public void normalize(GameEggDefinition definition, GameEgg gameEgg) {
        if (definition.supports(gameEgg)) {
            gameEgg.setDisplayName(definition.getDisplayName());
            gameEgg.setDescription(definition.getDescription());
            gameEgg.setModelDisplay(definition.getModelDisplay());
            gameEgg.setRarity(definition.getRarity());
            gameEgg.setGrowDuration(definition.getGrowDuration());
            gameEgg.setStats(definition.getStatsRange());
            gameObjectService.normalize(gameEgg.getEvolutions());
        }
    }

}
