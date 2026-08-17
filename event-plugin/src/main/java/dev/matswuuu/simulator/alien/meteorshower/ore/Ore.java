package dev.matswuuu.simulator.alien.meteorshower.ore;

import lombok.Data;
import org.bukkit.Material;

import java.util.UUID;

@Data
public class Ore {

    private final long blockKey;
    private final UUID worldId;
    private final int points;
    private final Material material;
    private final long respawnInterval;
    private long nextRespawn;

}
