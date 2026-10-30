package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.egg.config.AlienEggDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.random.IntRange;

import java.util.UUID;
import java.util.stream.Collectors;

public class GameEggFactory implements GameObjectFactory<AlienEggDefinition, AlienEgg> {

    private final GameObjectService gameObjectService;
    private final AlienService alienService;

    public GameEggFactory(GameObjectService gameObjectService,
                          AlienService alienService) {
        this.gameObjectService = gameObjectService;
        this.alienService = alienService;
    }

    @Override
    public Class<?> getDefinitionType() {
        return AlienEggDefinition.class;
    }

    @Override
    public AlienEgg create(AlienEggDefinition definition) {
        AlienEgg alienEgg = new AlienEgg();
        alienEgg.setId(UUID.randomUUID());
        alienEgg.setName(definition.getName());
        normalize(definition, alienEgg);
        return alienEgg;
    }

    @Override
    public void normalize(AlienEggDefinition definition, AlienEgg alienEgg) {
        if (definition.supports(alienEgg)) {
            alienEgg.setDisplayName(definition.getDisplayName());
            alienEgg.setDescription(definition.getDescription());
            alienEgg.setModelDisplay(definition.getModelDisplay());
            alienEgg.setRarity(definition.getRarity());
            alienEgg.setGrowDuration(definition.getGrowDuration());
            alienEgg.setSkipGrowPrice(definition.getSkipGrowPrice());
            alienEgg.setPlacementAllowedWorlds(definition.getPlacementAllowedWorlds());
            alienEgg.setAlien(gameObjectService.requireDefinition(definition.getAlienId()));
            alienEgg.setEvolutions(definition.getEvolutions().stream()
                    .map(gameObjectService::<AlienEvolution, AlienEvolutionDefinition>requireDefinition)
                    .collect(Collectors.toSet()));
            IntRange evolutionsRange = alienService.getEvolutionsRange(definition.getRarity());
            int min = Math.min(evolutionsRange.getMin(), alienEgg.getEvolutions().size());
            int max = Math.max(evolutionsRange.getMax(), alienEgg.getEvolutions().size());
            alienEgg.setEvolutionRange(new IntRange(min, max));
        }
    }

}
