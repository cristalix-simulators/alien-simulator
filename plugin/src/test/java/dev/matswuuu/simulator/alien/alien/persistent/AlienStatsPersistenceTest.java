package dev.matswuuu.simulator.alien.alien.persistent;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins that a save without stats reads back as an object with no stats rather than blowing up.
 *
 * <p>Stats are the only part of an alien a document round trip can lose: the display name, rarity and
 * model are all refilled from the definition by {@code AlienFactory#normalize}, but a stat's value is
 * the data. A legacy, hand-edited or partially migrated document can still arrive without the field,
 * and a {@code null} there used to propagate straight out of {@code getStats()} into a
 * {@code .stream()} - which surfaces as {@code Failed to load player data} and a kick, rather than as
 * one alien quietly having no stats.
 *
 * <p>The mirrored half of this is that a freshly constructed object has to be safe to read too, since
 * that is the state the document's own {@code read()} hands to {@code bind()}.
 */
class AlienStatsPersistenceTest {

    @BeforeAll
    static void registerGameObjectSubtypes() {
        // AlienSimulatorModule does this at bootstrap; the round trip resolves both registries.
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
        GameObjectDocument.REGISTRY.registerSubtype(Alien.TYPE, AlienDocument.class);
    }

    @Test
    void anEvolutionDocumentWithoutStatsReadsBackEmpty() {
        AlienEvolutionDocument document = new AlienEvolutionDocument();
        document.setId(java.util.UUID.randomUUID());
        document.setName("shell");
        // No stats set: what a document written before a stat existed looks like.

        AlienEvolution evolution = AlienEvolutionDocument.to(document);

        assertNotNull(evolution.getStats(), "A missing stats field must not become a null collection");
        assertTrue(evolution.getStats().isEmpty(), "An evolution with no persisted stats has none");
    }

    @Test
    void anAlienDocumentWithoutStatsReadsBackEmpty() {
        AlienDocument document = new AlienDocument();
        document.setId(java.util.UUID.randomUUID());
        document.setName("drone");

        Alien alien = GameObjectDocument.to(document);

        assertNotNull(alien.getStats(), "A missing stats field must not become a null collection");
        assertNotNull(alien.getEvolutions(), "A missing evolutions field must not become a null collection");
        assertTrue(alien.getStats().isEmpty(), "An alien with no persisted stats has none");
    }

    @Test
    void aFreshAlienCanBeReadWithoutThrowing() {
        Alien alien = new Alien();

        assertNotNull(alien.getStats(), "A new Alien must be safe to read before anything sets its stats");
        assertNotNull(alien.getEvolutions(), "A new Alien must be safe to read before anything sets its evolutions");
    }

    @Test
    void aFreshEvolutionCanBeReadWithoutThrowing() {
        AlienEvolution evolution = new AlienEvolution();

        assertNotNull(evolution.getStats(), "A new AlienEvolution must be safe to read");
    }

    @Test
    void writingAFreshAlienDoesNotThrow() {
        // The document's write path reads getStats() unguarded, and a fresh Alien has none until a
        // factory sets them. Saving one used to throw before it could be given any.
        Alien alien = new Alien();
        alien.setName("drone");

        AlienDocument document = GameObjectDocument.from(alien);

        assertNotNull(document.getStats(), "Writing a stat-less alien should still produce a document");
        assertTrue(document.getStats().isEmpty(), "A stat-less alien persists no stats");
    }

    @Test
    void aPersistedStatSurvivesTheRoundTripWithItsValue() {
        Alien alien = new Alien();
        alien.setName("drone");
        alien.setStats(stats(12));

        Alien reloaded = GameObjectDocument.to(GameObjectDocument.from(alien));

        assertEquals(1, reloaded.getStats().size(), "The alien's stat should survive the round trip");
        assertEquals(12, reloaded.getStats().iterator().next().getValue(),
                "A stat's value is the data; nothing here derives it");
    }

    private static Set<Stat> stats(double value) {
        FlatStat stat = new FlatStat();
        stat.setName("damage");
        stat.setValue(value);
        Set<Stat> stats = new LinkedHashSet<>();
        stats.add(stat);
        return stats;
    }

}