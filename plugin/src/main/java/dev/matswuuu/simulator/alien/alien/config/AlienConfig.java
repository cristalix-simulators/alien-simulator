package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.*;

@Data
public class AlienConfig implements GameObjectConfig {

    @Min(1)
    private int maxTier;
    @Min(0)
    private double alienTierUpgradeStatPercent;
    @Min(0)
    private double evolutionTierUpgradeStatPercent;
    @NotEmpty
    private Map<Rarity, IntRange> maxEvolutionsByRarity;
    @NotEmpty
    private Set<AlienDefinition> aliens;
    @NotEmpty
    private Set<AlienEvolutionDefinition> evolutions;
    @Min(0)
    private double offlineProductionPercent;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        List<GameObjectDefinition<?>> definitions = new ArrayList<>();
        definitions.addAll(aliens);
        definitions.addAll(evolutions);
        return definitions;
    }

}
