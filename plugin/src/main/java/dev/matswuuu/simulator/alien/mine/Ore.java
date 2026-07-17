package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.world.CustomBlockData;
import lombok.Data;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Data
public class Ore implements GameObject {

    public static final String TYPE = "ore";

    private String name;
    private String displayName;
    private Duration respawnInterval;
    private float hardness;
    private Map<String, BigNumber> loot;

    private CustomBlockData originalBlockData;
    private CustomBlockData currentBlockData;
    private String worldName;
    private UUID worldId;
    private long nextRespawnTime;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return "";
    }

}
