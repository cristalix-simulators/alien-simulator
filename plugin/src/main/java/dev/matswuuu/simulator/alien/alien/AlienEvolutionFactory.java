package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.range.StatRange;

import java.util.Optional;
import java.util.UUID;

public class AlienEvolutionFactory implements GameObjectFactory<AlienEvolutionDefinition, AlienEvolution> {

    private final StatService statService;
    private final ConfigSupplier<AlienConfig> alienConfig;

    public AlienEvolutionFactory(StatService statService,
                                 ConfigSupplier<AlienConfig> alienConfig) {
        this.statService = statService;
        this.alienConfig = alienConfig;
    }

    @Override
    public Class<?> getDefinitionType() {
        return AlienEvolutionDefinition.class;
    }

    @Override
    public AlienEvolution create(AlienEvolutionDefinition definition) {
        AlienEvolution evolution = new AlienEvolution();
        evolution.setId(UUID.randomUUID());
        evolution.setName(definition.getName());
        evolution.setTier(1);
        evolution.setRawStats(definition.getStats().random());
        normalize(definition, evolution);
        return evolution;
    }

    @Override
    public void normalize(AlienEvolutionDefinition definition, AlienEvolution evolution) {
        if (definition.supports(evolution)) {
            evolution.setDisplayName(definition.getDisplayName());
            evolution.setRarity(definition.getRarity());
            // A merged evolution sits above its roll range by design: AlienService#mergeAliens scales
            // its stats by the evolution tier-up percent on every merge and stores the result. Clamping
            // the stored value directly would undo that bonus on the next load, so the base roll is
            // recovered first (stored divided by the bonus for this evolution's tier), clamped into the
            // range, and only then is the bonus re-applied. For a fresh evolution the tier is 1, the
            // multiplier is 1, and this collapses to a plain clamp.
            int tier = Math.max(1, evolution.getTier());
            evolution.setTier(tier);
            double multiplier = Math.pow(1 + alienConfig.get().getEvolutionTierUpgradeStatPercent(), tier - 1);
            for (Stat stat : evolution.getRawStats()) {
                Optional<? extends StatRange<?>> range = definition.getStats().findRange(stat);
                if (range.isEmpty()) {
                    continue;
                }
                double base = stat.getValue() / multiplier;
                double clampedBase = range.get().getValue().normalize(base);
                if (clampedBase != base) {
                    stat.setValue(clampedBase * multiplier);
                }
            }
            statService.enrich(evolution);
        }
    }

}
