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
    private long lastBreakTime;

    /**
     * Whether this ore has already been mined and is waiting out its respawn interval.
     *
     * <p>The liveness signal is the block, not {@link #getLastBreakTime()}: that timestamp only
     * says when the ore was broken, and an ore that has not been touched since
     * the last respawn also carries a timestamp in the past. The block is the thing that actually
     * moved, so it is what {@code OreService#updateOres}, {@code #refreshMine} and
     * {@code #breakOres} all key off - and what a mining hit has to be filtered against so that an
     * area-mining pickaxe cannot re-break and re-loot the same dead blocks.
     */
    public boolean isMined() {
        CustomBlockData blockData = getCurrentBlockData();
        return blockData == null || blockData.getTypeId() == Material.AIR.getId();
    }

    /**
     * Whether this ore is mined and its respawn interval has not run out yet, so that the player's
     * saved data has to remember when it was broken.
     *
     * <p>Only such an ore carries state worth saving. A loaded ore is always restored as mined (see
     * {@code OreDocument#bind}), so an ore that was standing, or whose interval had already passed,
     * just respawns on the first {@code OreService#updateOres} tick. An ore that is not saved at all
     * is rebuilt standing from the map's preset by {@code OreService#initializeOres}. Either way the
     * player sees a standing ore, so neither needs a saved entry.
     *
     * <p>The check uses the base {@link #getRespawnInterval()}. The player's ore respawn speed stat
     * can only shorten the real wait, so this never drops an ore that is still waiting. An ore with no
     * interval yet (it has not been normalized against its definition) is always kept, to be safe.
     */
    public boolean isAwaitingRespawn(long now) {
        if (!isMined()) {
            return false;
        }
        return respawnInterval == null || lastBreakTime + respawnInterval.toMillis() > now;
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
