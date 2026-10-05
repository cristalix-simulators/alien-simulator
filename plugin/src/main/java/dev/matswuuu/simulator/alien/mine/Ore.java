package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.world.CustomBlockData;
import lombok.Data;
import org.bukkit.Material;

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

    /**
     * Whether this ore has already been mined and is waiting out its respawn interval.
     *
     * <p>The liveness signal is the block, not {@link #getNextRespawnTime()}: that timestamp only
     * says when the ore becomes eligible to come back, and an ore that has not been touched since
     * the last respawn also carries a timestamp in the future. The block is the thing that actually
     * moved, so it is what {@code OreService#updateOres}, {@code #refreshMine} and
     * {@code #breakOres} all key off - and what a mining hit has to be filtered against so that an
     * area-mining pickaxe cannot re-break and re-loot the same dead blocks.
     */
    public boolean isMined() {
        CustomBlockData blockData = getCurrentBlockData();
        return blockData == null || blockData.getTypeId() == Material.AIR.getId();
    }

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
