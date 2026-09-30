package dev.matswuuu.simulator.alien.game.entity.hook;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import org.bukkit.Location;

import java.util.Optional;

/**
 * Supplied by the hosting event so that an {@code EggThief} can steal from it.
 *
 * <p>An event with nothing to steal simply does not register an implementation. The thief then
 * idles rather than misbehaving — see the null-provider handling in the thief's goals.
 */
public interface StealableProvider {

    /**
     * @param thief the mob looking for something to steal
     * @param radius search radius in blocks
     * @return the nearest available stealable, or empty if there is none
     */
    Optional<Stealable> findStealable(AbstractEntity thief, double radius);

    /**
     * Called once the thief has reached the stealable and taken it.
     */
    void onStolen(Stealable stealable);

    /**
     * Called when the thief dies while carrying, at the location it died.
     */
    void onDropped(Stealable stealable, Location location);

    /**
     * Called when the carry countdown expires.
     */
    void onExpired(Stealable stealable);

}
