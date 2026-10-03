package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins that merging two aliens produces a third one instead of editing the two it was given.
 *
 * <p>{@code mergeAliens} collects the survivors by name and then scales their values. If the collected
 * stats are the instances the inputs still hold, that scaling lands on the inputs - and one of them is
 * only removed from its slot afterwards, not from every reference to it. The auto-merge path is a loop
 * that keeps merging while a pair matches, so a stat can be scaled more than once across iterations
 * without anything looking wrong.
 *
 * <p>This is the same shape as the bug {@code Aura#getStats()} had in simulator-core: a "result" that
 * is really a view onto somebody else's mutable state. The fix is the same too - copy before writing.
 */
class AlienServiceMergeTest {

    private static final double STAT_PERCENT = 0.5;
    private static final double EVOLUTION_PERCENT = 0.25;
    private static final int MAX_TIER = 10;

    @Test
    void mergingLeavesTheInputAliensUnchanged() {
        Alien first = alien("drone", 1, 10);
        Alien second = alien("drone", 1, 20);

        service().mergeAliens(first, second);

        assertEquals(10, statValue(first, "damage"), "The first input's stat was scaled by the merge");
        assertEquals(20, statValue(second, "damage"), "The second input's stat was scaled by the merge");
        assertEquals(4, statValue(evolution(first, "shell"), "armor"),
                "The first input's evolution stat was scaled by the merge");
    }

    @Test
    void theMergedAlienOwnsItsStats() {
        Alien first = alien("drone", 1, 10);
        Alien second = alien("drone", 1, 20);

        Alien merged = service().mergeAliens(first, second);

        assertNotSame(stat(first, "damage"), stat(merged, "damage"),
                "The merged alien shares a Stat instance with an input, so writing to one writes to both");
        assertNotSame(evolution(first, "shell"), evolution(merged, "shell"),
                "The merged alien shares an AlienEvolution instance with an input");
    }

    @Test
    void mergingScalesTheSurvivorOnce() {
        Alien first = alien("drone", 1, 10);
        Alien second = alien("drone", 1, 20);

        Alien merged = service().mergeAliens(first, second);

        // The survivor is the larger of the two, scaled once: 20 * 1.5.
        assertEquals(30, statValue(merged, "damage"), "The merged stat is not the survivor scaled once");
        assertEquals(5, statValue(evolution(merged, "shell"), "armor"),
                "The evolution bonus must be applied once, not once per colliding name");
    }

    @Test
    void eachTierUpScalesItsOwnResultExactlyOnce() {
        Alien base = alien("drone", 1, 10);

        Alien once = service().mergeAliens(base, alien("drone", 1, 20));
        Alien twice = service().mergeAliens(once, alien("drone", 2, 20));

        // Each tier multiplies once, so 20 -> 30 -> 45 is correct and each input stayed untouched. What
        // must not happen is one merge scaling the same stat twice: that would give 50.6 here, and 67.5
        // at the second tier.
        assertEquals(30, statValue(once, "damage"), "The first merge did not scale the survivor once");
        assertEquals(45, statValue(twice, "damage"), "A tier-up must scale once, not twice");
        assertEquals(10, statValue(base, "damage"), "The original alien was scaled by a later merge");
    }

    /**
     * The case that actually moved. Evolution scaling used to live in the collector's merge function,
     * which only runs for a name both aliens carry, so an evolution only one parent had reached the
     * tier-up alien unscaled.
     */
    @Test
    void anEvolutionOnlyOneParentCarriesIsStillScaled() {
        Alien first = alienWithEvolution("drone", 1, 10, "shell", 4);
        Alien second = alienWithEvolution("drone", 1, 20, "wing", 6);

        Alien merged = service().mergeAliens(first, second);

        assertEquals(5, statValue(evolution(merged, "shell"), "armor"),
                "An evolution only the first parent had must still get the tier bonus");
        assertEquals(7.5, statValue(evolution(merged, "wing"), "armor"),
                "An evolution only the second parent had must still get the tier bonus");
    }

    /**
     * Pins the asymmetry with the stat block above it: stats keep the larger of two same-named values,
     * evolutions keep the first. The second parent's evolution stats are dropped, not compared.
     */
    @Test
    void sameNamedEvolutionsKeepTheFirstParentsStats() {
        Alien first = alienWithEvolution("drone", 1, 10, "shell", 40);
        Alien second = alienWithEvolution("drone", 1, 20, "shell", 8);

        Alien merged = service().mergeAliens(first, second);

        assertEquals(50, statValue(evolution(merged, "shell"), "armor"),
                "Evolutions are first-wins, not max-wins: the second parent's 8 is dropped, not scaled");
        assertEquals(40, statValue(evolution(first, "shell"), "armor"),
                "The surviving evolution is a copy; the first parent keeps its own value");
        assertEquals(8, statValue(evolution(second, "shell"), "armor"),
                "The second parent's evolution was scaled even though it lost");
    }

    @Test
    void theMergedAlienCarriesTheDescriptionItWillRender() {
        Alien first = alien("drone", 1, 10);

        Alien merged = service().mergeAliens(first, alien("drone", 1, 20));

        // Note this cannot observe the value the factory really produces: AlienDefinition.getDescription()
        // returns a hardcoded "", so a merged alien carries "" rather than null in practice either way.
        // What is pinned is that the field is carried over rather than left unset.
        assertEquals(first.getDescription(), merged.getDescription(),
                "A merged alien is built by hand and never normalized, so an unset field stays null");
    }

    private static AlienService service() {
        return new AlienService(stubConfig());
    }

    private static ConfigSupplier<AlienConfig> stubConfig() {
        AlienConfig config = new AlienConfig();
        config.setMaxTier(MAX_TIER);
        config.setAlienTierUpgradeStatPercent(STAT_PERCENT);
        config.setEvolutionTierUpgradeStatPercent(EVOLUTION_PERCENT);
        return new ConfigSupplier<>() {
            @Override
            public AlienConfig get() {
                return config;
            }

            @Override
            public void onReload(Consumer<AlienConfig> oldConfig, Consumer<AlienConfig> newConfig) {

            }
        };
    }

    private static Alien alienWithEvolution(String name, int tier, double damage, String evolutionName, double armor) {
        Alien alien = alien(name, tier, damage);
        alien.setEvolutions(new LinkedHashSet<>(Set.of(evolution(evolutionName, armor))));
        return alien;
    }

    private static Alien alien(String name, int tier, double damage) {
        Alien alien = new Alien();
        alien.setId(UUID.randomUUID());
        alien.setName(name);
        alien.setDisplayName(name);
        alien.setTier(tier);
        alien.setRarity(Rarity.RARE);
        alien.setProductionAmount(BigNumber.ZERO);
        alien.setDescription("Дрон");
        alien.setStats(stats("damage", damage));
        alien.setEvolutions(new LinkedHashSet<>(Set.of(evolution("shell", 4))));
        return alien;
    }

    private static AlienEvolution evolution(String name, double armor) {
        AlienEvolution evolution = new AlienEvolution();
        evolution.setId(UUID.randomUUID());
        evolution.setName(name);
        evolution.setRarity(Rarity.RARE);
        evolution.setStats(stats("armor", armor));
        return evolution;
    }

    private static Set<Stat> stats(String name, double value) {
        FlatStat stat = new FlatStat();
        stat.setName(name);
        stat.setDisplayName("Урон");
        stat.setValue(value);
        Set<Stat> stats = new LinkedHashSet<>();
        stats.add(stat);
        return stats;
    }

    private static Stat stat(Alien alien, String name) {
        return alien.getStats().stream()
                .filter(stat -> name.equals(stat.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static double statValue(Alien alien, String name) {
        return stat(alien, name).getValue();
    }

    private static AlienEvolution evolution(Alien alien, String name) {
        return alien.getEvolutions().stream()
                .filter(evolution -> name.equals(evolution.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static double statValue(AlienEvolution evolution, String name) {
        return evolution.getStats().stream()
                .filter(stat -> name.equals(stat.getName()))
                .map(Stat::getValue)
                .findFirst()
                .orElseThrow();
    }

}