package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.game.GameObjectFactory;

public class GameEggFactory implements GameObjectFactory<GameEggDefinition, GameEgg> {

    @Override
    public Class<?> getDefinitionType() {
        return GameEggDefinition.class;
    }

    @Override
    public GameEgg create(GameEggDefinition definition) {
        GameEgg gameEgg = new GameEgg();
        gameEgg.setName(definition.getName());
        gameEgg.setDisplayName(definition.getDisplayName());
        gameEgg.setDescription(definition.getDescription());
        gameEgg.setModelDisplay(definition.getModelDisplay());
        return gameEgg;
    }

    @Override
    public void normalize(GameEggDefinition definition, GameEgg gameEgg) {
        if (definition.supports(gameEgg)) {
            gameEgg.setDisplayName(definition.getDisplayName());
            gameEgg.setDescription(definition.getDescription());
            gameEgg.setModelDisplay(definition.getModelDisplay());
        }
    }

}
