package dev.matswuuu.simulator.alien.game.entity.mobs;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import net.minecraft.server.v1_12_R1.World;

import java.util.function.Function;

/**
 * Selects which NMS mob class a config definition spawns.
 *
 * <p>The names are bound from YAML by Jackson's default enum naming, so they are upper case.
 */
public enum AlienMobType {

    /**
     * Plain melee bruiser. The default, and the safest pick for an event whose mobs exist to walk
     * at a tower.
     */
    BRUISER(AlienBruiser::new),

    /**
     * Ranged acid spitter; its splash potion applies slowness to whatever it hits, including the
     * players defending the tower.
     */
    SPITTER(AcidSpitter::new),

    /**
     * Ranged fireball thrower.
     */
    IFRIT(AlienIfrit::new),

    /**
     * Melee bruiser that ignites the ground under its target. Note this damages the tower's
     * surroundings, not the tower itself.
     */
    BRUTE(MagmaBrute::new),

    /**
     * Egg thief. Carries nothing unless a {@code StealableProvider} is supplied, and star-expedition
     * supplies none, so a thief spawned here idles instead of attacking. Pick {@link #BRUISER} or
     * {@link #SPITTER} for this event.
     */
    THIEF(EggThief::new);

    private final Function<World, AbstractEntity> factory;

    AlienMobType(Function<World, AbstractEntity> factory) {
        this.factory = factory;
    }

    /**
     * @param world the world to construct the mob in
     * @return a freshly constructed mob. Its goals are already installed by the
     * {@link AbstractEntity} constructor.
     */
    public AbstractEntity create(World world) {
        return factory.apply(world);
    }
}
