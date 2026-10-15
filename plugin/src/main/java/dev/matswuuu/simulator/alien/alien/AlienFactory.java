package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.stat.StatService;

import java.util.HashSet;
import java.util.UUID;

public class AlienFactory implements GameObjectFactory<AlienDefinition, Alien> {

    private final GameObjectService gameObjectService;
    private final StatService statService;

    public AlienFactory(GameObjectService gameObjectService,
                        StatService statService) {
        this.gameObjectService = gameObjectService;
        this.statService = statService;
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
        alien.setRawStats(definition.getStats().random());
        alien.setEvolutions(new HashSet<>());
        alien.setTier(1);
        normalize(definition, alien);
        return alien;
    }

    @Override
    public void normalize(AlienDefinition definition, Alien alien) {
        if (definition.supports(alien)) {
            alien.setDisplayName(definition.getDisplayName());
            alien.setDescription(definition.getDescription());
            alien.setModelDisplay(definition.getModelDisplay());
            alien.setRarity(definition.getRarity());
            alien.setProductionAmount(definition.getProductionAmount());
            gameObjectService.normalize(alien.getEvolutions());
            // Deliberately no StatRangeSet#normalize here. It clamps a stat into the range the
            // definition rolls from, but that range only describes a fresh roll: AlienService#mergeAliens
            // scales a stat by the tier-up percent on every merge and stores the result, so a merged
            // alien sits above its range by design. Clamping on load therefore undid the tier bonus -
            // silently, one login after the merge. A fresh roll is already inside the range
            // (DoubleRange#random draws within it), so nothing is given up by not re-clamping.
            //
            // enrich still fills the display data a clamp would otherwise have copied off the range.
            statService.enrich(alien);
        }
    }

}
