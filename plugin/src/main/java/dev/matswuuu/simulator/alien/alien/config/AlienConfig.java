package dev.matswuuu.simulator.alien.alien.config;

import dev.matswuuu.config.wada.sound.SoundProperties;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.*;

@Data
public class AlienConfig implements GameObjectConfig {

    @Min(1)
    private int maxTier;
    @PositiveOrZero
    private double alienTierUpgradeStatPercent;
    @PositiveOrZero
    private double evolutionTierUpgradeStatPercent;
    @Positive
    private double offlineProductionPercent;
    @NotEmpty
    private Map<Rarity, IntRange> maxEvolutionsByRarity;
    @NotEmpty
    private Set<AlienDefinition> aliens;
    @NotEmpty
    private Set<AlienEvolutionDefinition> evolutions;
    @NotNull
    private Set<EvolutionCleanserDefinition> evolutionCleansers = Collections.emptySet();
    @NotNull
    private Set<EvolutionSelectorDefinition> evolutionSelectors = Collections.emptySet();
    private SoundProperties sellEthereumSound;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        List<GameObjectDefinition<?>> definitions = new ArrayList<>();
        definitions.addAll(aliens);
        definitions.addAll(evolutions);
        definitions.addAll(evolutionCleansers);
        definitions.addAll(evolutionSelectors);
        return definitions;
    }

}
