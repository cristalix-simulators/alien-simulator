package dev.matswuuu.simulator.alien.meteorshower.ore;

import dev.matswuuu.simulator.alien.meteorshower.player.MeteorShowerPlayer;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

public class OreEventListener implements Listener {

    private final OreService oreService;

    public OreEventListener(OreService oreService) {
        this.oreService = oreService;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        MeteorShowerPlayer eventPlayer = event.getPlayer().getBungeePlayer();
        oreService.getOre(event.getBlock()).ifPresent(ore -> {
            if (ore.getNextRespawn() > 0) return;
            eventPlayer.setGamePoints(eventPlayer.getGamePoints() + ore.getPoints());
            ore.setNextRespawn(System.currentTimeMillis() + ore.getRespawnInterval());
            event.getBlock().setType(Material.AIR);
        });
    }

}
