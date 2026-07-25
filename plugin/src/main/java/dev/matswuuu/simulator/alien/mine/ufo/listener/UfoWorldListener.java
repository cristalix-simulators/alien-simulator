package dev.matswuuu.simulator.alien.mine.ufo.listener;

import dev.matswuuu.simulator.alien.mine.ufo.UfoService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class UfoWorldListener implements Listener {

    private final UfoService ufoService;

    public UfoWorldListener(UfoService ufoService) {
        this.ufoService = ufoService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (ufoService.isInMiningWorld(simulatorPlayer)) {
            ufoService.spawnUfo(simulatorPlayer);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        ufoService.despawnUfo(simulatorPlayer);
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        ufoService.despawnUfo(simulatorPlayer);

        if (ufoService.isInMiningWorld(simulatorPlayer)) {
            ufoService.spawnUfo(simulatorPlayer);
        }
    }

}
