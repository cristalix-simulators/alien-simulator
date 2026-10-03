package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.config.FlatStatDefinition;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.stat.range.FlatStatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins that the tier bonus a merge grants survives being saved and loaded again.
 *
 * <p>{@code AlienService#mergeAliens} scales a stat by the tier-up percent and stores the result, so a
 * merged alien deliberately sits above the range its definition rolls from. {@code AlienFactory#normalize}
 * used to run the loaded object back through {@code StatRangeSet#normalize}, which clamps a stat into
 * that range - so the bonus was undone one login after the merge, with nothing logged and nothing shown.
 * The range describes a fresh roll, not an upgraded alien, so it is not an invariant to enforce on load.
 */
class AlienTierBonusTest {

    private static final double RANGE_MAX = 15;
    /** 5, so the merged evolution value of 6 sits above it. */
    private static final double EVOLUTION_RANGE_MAX = 5;
    private static final double STAT_PERCENT = 0.5;
    private static final int MAX_TIER = 10;

    @Test
    void aMergedAlienKeepsItsTierBonusAcrossALoad() {
        AlienConfig config = alienConfig();
        AlienService alienService = new AlienService(stub(config));

        Alien merged = alienService.mergeAliens(alien(10), alien(20));
        // 20 * (1 + 0.5): above the definition range, on purpose.
        assertEquals(30, statValue(merged), "The merge should have scaled the survivor past the range");

        // The load path: normalize is what every deserialized alien goes through on login.
        factory().normalize(alienDefinition(), merged);

        assertEquals(30, statValue(merged),
                "Normalizing a loaded alien must not clamp away a tier bonus it is supposed to keep");
    }

    @Test
    void aMergedEvolutionKeepsItsTierBonusAcrossALoad() {
        AlienService alienService = new AlienService(stub(alienConfig()));

        Alien first = alien(10);
        Alien second = alien(20);
        first.setEvolutions(new LinkedHashSet<>(Set.of(evolution("shell", 4))));

        Alien merged = alienService.mergeAliens(first, second);
        assertEquals(6, evolutionStatValue(merged, "shell"),
                "The evolution bonus should have been applied: 4 * (1 + 0.5)");

        // The load path reaches an evolution through AlienFactory -> GameObjectService#normalize, which
        // routes here. Called directly because an unconfigured GameObjectService would silently skip it.
        AlienEvolution loaded = merged.getEvolutions().iterator().next();
        new AlienEvolutionFactory(statService()).normalize(evolutionDefinition(), loaded);

        assertEquals(6, evolutionStatValue(merged, "shell"),
                "Normalizing must not clamp away an inherited evolution's tier bonus");
    }

    @Test
    void aFreshAlienIsStillEnrichedOnNormalize() {
        // Dropping the range copy must not drop the display data: a stat loaded from persistence has
        // only a name and a value, so something has to put the display fields back.
        Alien alien = alien(10);
        assertNull(statOf(alien).getDisplayName(), "The fixture starts with an un-enriched stat");

        factory().normalize(alienDefinition(), alien);

        assertEquals("Урон", statOf(alien).getDisplayName(),
                "Normalize is the only thing that fills a persisted stat's display data");
    }

    @Test
    void aStatBelowTheRangeIsLeftAlone() {
        // The clamp used to raise a low stat to the range minimum too. Nothing produces one today, but
        // silently rewriting a stored value is not this method's job either.
        Alien alien = alien(1);

        factory().normalize(alienDefinition(), alien);

        assertEquals(1, statValue(alien), "Normalize should not rewrite a stored value into the range");
    }

    private static AlienFactory factory() {
        return new AlienFactory(new GameObjectService(), statService());
    }

    private static AlienDefinition alienDefinition() {
        AlienDefinition definition = new AlienDefinition();
        definition.setName("drone");
        definition.setDisplayName("Дрон");
        definition.setRarity(Rarity.RARE);
        definition.setProductionAmount(new BigNumber(1));
        definition.setStats(statRangeSet("damage", RANGE_MAX));
        return definition;
    }

    private static AlienEvolutionDefinition evolutionDefinition() {
        AlienEvolutionDefinition definition = new AlienEvolutionDefinition();
        definition.setName("shell");
        definition.setDisplayName("Панцирь");
        definition.setRarity(Rarity.RARE);
        // Named for the stat the evolution actually carries, and capped low enough that the tier bonus
        // lands above it - otherwise the clamp would have nothing to do and the test would pass either way.
        definition.setStats(statRangeSet("armor", EVOLUTION_RANGE_MAX));
        return definition;
    }

    private static Alien alien(double damage) {
        Alien alien = new Alien();
        alien.setName("drone");
        alien.setTier(1);
        alien.setRarity(Rarity.RARE);
        alien.setStats(stats("damage", damage));
        alien.setEvolutions(new LinkedHashSet<>());
        return alien;
    }

    private static AlienEvolution evolution(String name, double armor) {
        AlienEvolution evolution = new AlienEvolution();
        evolution.setName(name);
        evolution.setRarity(Rarity.RARE);
        evolution.setStats(stats("armor", armor));
        return evolution;
    }

    private static Set<Stat> stats(String name, double value) {
        FlatStat stat = new FlatStat();
        stat.setName(name);
        stat.setValue(value);
        Set<Stat> stats = new LinkedHashSet<>();
        stats.add(stat);
        return stats;
    }

    private static StatRangeSet statRangeSet(String statName, double max) {
        FlatStatRange range = new FlatStatRange();
        range.setName(statName);
        range.setDisplayName("Урон");
        range.setTextureDisplay(texture());
        range.setValue(new DoubleRange(1, max));

        StatRangeSet set = new StatRangeSet();
        set.setCount(new IntRange(1, 1));
        set.setStats(Set.of(range));
        return set;
    }

    private static StatService statService() {
        FlatStatDefinition definition = new FlatStatDefinition();
        definition.setName("damage");
        definition.setDisplayName("Урон");
        definition.setDescription("Урон");
        definition.setTextureDisplay(texture());

        StatConfig config = new StatConfig();
        config.setStats(Set.of(definition));
        config.setDefaultStats(Collections.emptySet());
        return new StatService(stub(config));
    }

    private static TextureDisplay texture() {
        TextureDisplay display = new TextureDisplay();
        display.setPath("textures/gui/stats/damage.png");
        display.setHash("abc123");
        return display;
    }

    private static AlienConfig alienConfig() {
        AlienConfig config = new AlienConfig();
        config.setMaxTier(MAX_TIER);
        config.setAlienTierUpgradeStatPercent(STAT_PERCENT);
        config.setEvolutionTierUpgradeStatPercent(STAT_PERCENT);
        return config;
    }

    private static <T> ConfigSupplier<T> stub(T value) {
        return new ConfigSupplier<>() {
            @Override
            public T get() {
                return value;
            }

            @Override
            public void onReload(Consumer<T> oldConfig, Consumer<T> newConfig) {

            }
        };
    }

    private static Stat statOf(Alien alien) {
        Collection<Stat> stats = alien.getStats();
        assertEquals(1, stats.size(), "The fixture holds exactly one stat");
        return stats.iterator().next();
    }

    private static double statValue(Alien alien) {
        return statOf(alien).getValue();
    }

    private static double evolutionStatValue(Alien alien, String evolutionName) {
        return alien.getEvolutions().stream()
                .filter(evolution -> evolutionName.equals(evolution.getName()))
                .flatMap(evolution -> evolution.getStats().stream())
                .filter(stat -> "armor".equals(stat.getName()))
                .map(Stat::getValue)
                .findFirst()
                .orElseThrow();
    }

}