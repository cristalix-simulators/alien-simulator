package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.alien.game.entity.config.RespawnableEntityDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AlienSpawnServiceTest {

    private static RespawnableEntityDefinition definition(String displayName, double maxHealth,
                                                          double damage, double movementSpeed,
                                                          double knockbackResistance) {
        RespawnableEntityDefinition definition = new RespawnableEntityDefinition();
        definition.setName(displayName);
        definition.setDisplayName(displayName);
        definition.setMaxHealth((int) maxHealth);
        definition.setDamage((int) damage);
        definition.setMovementSpeed(movementSpeed);
        definition.setKnockbackResistance(knockbackResistance);
        return definition;
    }

    @Test
    @DisplayName("every configured stat reaches the mob profile")
    void mapsEveryStat() {
        AlienMobProfile profile = AlienSpawnService.toProfile(
                definition("Космический разведчик", 140, 11, 0.4D, 0.35D));

        assertEquals("Космический разведчик", profile.getDisplayName());
        assertEquals(140.0D, profile.getMaxHealth());
        assertEquals(11.0D, profile.getDamage());
        assertEquals(0.4D, profile.getMovementSpeed());
        assertEquals(0.35D, profile.getKnockbackResistance());
    }

    @Test
    @DisplayName("follow range falls back to the profile default when unset")
    void followRangeDefaults() {
        RespawnableEntityDefinition definition = definition("Хранитель артефакта", 420, 20, 0.25D, 0.9D);
        assertEquals(32.0D, AlienSpawnService.toProfile(definition).getFollowRange());
    }

    @Test
    @DisplayName("a configured follow range is honoured")
    void followRangeIsConfigurable() {
        RespawnableEntityDefinition definition = definition("Фазовый охотник", 240, 16, 0.32D, 0.55D);
        definition.setFollowRange(48.0D);
        assertEquals(48.0D, AlienSpawnService.toProfile(definition).getFollowRange());
    }

    @Test
    @DisplayName("a definition without a model display still produces a usable profile")
    void modelDisplayIsOptional() {
        AlienMobProfile profile = AlienSpawnService.toProfile(
                definition("Космический разведчик", 140, 11, 0.4D, 0.35D));
        assertNull(profile.getModelDisplay());
    }
}
