package dev.matswuuu.simulator.alien.mine.listener;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.event.block.FakeBlockBreakEvent;
import dev.matswuuu.simulator.util.WorldUtils;
import net.minecraft.server.v1_12_R1.Block;
import net.minecraft.server.v1_12_R1.BlockPosition;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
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

        int radius = pickaxe.getRadius();
        Set<BlockPosition> blocks = switch (getPlane(player)) {
            case XZ -> getBlocks(radius, position, (a, b) -> new int[]{a, 0, b});
            case XY -> getBlocks(radius, position, (a, b) -> new int[]{a, b, 0});
            case YZ -> getBlocks(radius, position, (a, b) -> new int[]{0, a, b});
        };
        blocks.add(position);

        Set<Ore> ores = blocks.stream()
                .map(pos -> simulatorPlayer.getOre(worldId, WorldUtils.getBlockKey(pos)))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toSet());
        oreService.mineOre(simulatorPlayer, ores);
    }

    private Set<BlockPosition> getBlocks(int radius,
                                         BlockPosition mid,
                                         BiFunction<Integer, Integer, int[]> function) {
        Set<BlockPosition> blocks = new HashSet<>();
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) continue;
                int[] offset = function.apply(a, b);
                blocks.add(mid.add(offset[0], offset[1], offset[2]));
            }
        }
        return blocks;
    }

    private Plane getPlane(Player player) {
        float pitch = player.getLocation().getPitch();

        // Looking mostly up/down -> horizontal plane
        if (Math.abs(pitch) > 60) {
            return Plane.XZ;
        }

        float yaw = player.getLocation().getYaw();
        yaw = (yaw % 360 + 360) % 360; // Normalize to 0-360

        if (yaw >= 45 && yaw < 135) {
            // West
            return Plane.YZ;
        } else if (yaw >= 135 && yaw < 225) {
            // North
            return Plane.XY;
        } else if (yaw >= 225 && yaw < 315) {
            // East
            return Plane.YZ;
        } else {
            // South
            return Plane.XY;
        }
    }

    private enum Plane {
        XZ, XY, YZ
    }

}
