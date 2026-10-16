package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.range.StatRange;

import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

public class AlienFactory implements GameObjectFactory<AlienDefinition, Alien> {

    private final GameObjectService gameObjectService;
    private final StatService statService;
    private final ConfigSupplier<AlienConfig> alienConfig;

    public AlienFactory(GameObjectService gameObjectService,
                        StatService statService,
                        ConfigSupplier<AlienConfig> alienConfig) {
        this.gameObjectService = gameObjectService;
        this.statService = statService;
        this.alienConfig = alienConfig;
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
            int alienTier = Math.max(1, alien.getTier());
            alien.setTier(alienTier);
            migrateLegacyEvolutionTiers(alien, alienTier);
            gameObjectService.normalize(alien.getEvolutions());
            // A merged alien sits above its roll range by design: AlienService#mergeAliens scales a
            // stat by the tier-up percent on every merge and stores the result. Clamping the stored
            // value directly would undo that bonus on the next load, so the base roll is recovered
            // first (stored divided by the bonus for this alien's tier), clamped into the range, and
            // only then is the bonus re-applied. For a tier-1 alien the multiplier is 1, so this
            // collapses to a plain clamp. A fresh roll is already inside the range
            // (DoubleRange#random draws within it), so legitimate values pass through untouched.
            //
            // enrich still fills the display data a clamp would otherwise have copied off the range.
            double multiplier = Math.pow(1 + alienConfig.get().getAlienTierUpgradeStatPercent(), alienTier - 1);
            for (Stat stat : alien.getRawStats()) {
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
            statService.enrich(alien);
        }
    }

    /**
     * Evolutions persisted before they tracked their own tier load with {@code tier == 0}. Their stored
     * stats may already carry merge bonuses, but without a tier the evolution factory would treat them
     * as fresh (multiplier 1) and clamp the bonus away. An evolution that already sits above its roll
     * range must have been merged, so it inherits the parent alien's tier; one still inside its range
     * is indistinguishable from fresh and keeps tier 1, which preserves its value exactly.
     */
    private void migrateLegacyEvolutionTiers(Alien alien, int alienTier) {
        for (AlienEvolution evolution : alien.getEvolutions()) {
            if (evolution.getTier() >= 1) {
                continue;
            }
            evolution.setTier(isAboveRollRange(evolution) ? alienTier : 1);
        }
    }

    private boolean isAboveRollRange(AlienEvolution evolution) {
        Optional<AlienEvolutionDefinition> definition =
                gameObjectService.<AlienEvolution, AlienEvolutionDefinition>getDefinition(evolution.getName());
        if (definition.isEmpty()) {
            return false;
        }
        StatRange<?> range;
        for (Stat stat : evolution.getRawStats()) {
            Optional<? extends StatRange<?>> found = definition.get().getStats().findRange(stat);
            if (found.isPresent() && stat.getValue() > found.get().getValue().getMax()) {
                return true;
            }
        }
        return false;
    }

}
