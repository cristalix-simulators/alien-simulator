package dev.matswuuu.simulator.alien.game.entity.hook;

import lombok.Data;
import org.bukkit.Location;

/**
 * A thing an {@code EggThief} can carry off.
 *
 * <p>The library never inspects {@link #getHandle()}. The hosting event owns whatever was
 * actually stolen, and decides what dropping, expiring or losing it means.
 */
@Data
public class Stealable {

    private final Location location;
    private final Object handle;

}
