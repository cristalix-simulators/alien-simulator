package dev.matswuuu.simulator.alien.mine.listener;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.event.block.FakeBlockBreakEvent;
import dev.matswuuu.simulator.util.WorldUtils;
import net.minecraft.server.v1_12_R1.BlockPosition;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class FakeBlockBreakOreEventListener implements Listener {

    private final OreService oreService;

    public FakeBlockBreakOreEventListener(OreService oreService) {
        this.oreService = oreService;
    }

    @EventHandler
    public void onEvent(FakeBlockBreakEvent event) {
        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = simulatorPlayer.getCurrentWorld().getId();
        BlockPosition position = event.getPosition();

        OrePickaxe pickaxe = simulatorPlayer.getPickaxe();
        if (pickaxe == null) return;

        Set<Ore> ores = getCube(pickaxe.getRadius(), position).stream()
                .map(pos -> simulatorPlayer.getOre(worldId, WorldUtils.getBlockKey(pos)))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toSet());
        oreService.mineOre(simulatorPlayer, ores);
    }

    private Set<BlockPosition> getCube(int radius, BlockPosition center) {
        Set<BlockPosition> blocks = new HashSet<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    blocks.add(center.add(x, y, z));
                }
            }
        }
        return blocks;
    }

}
