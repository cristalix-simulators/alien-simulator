package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.tycoonplate.data.TycoonPlate;
import gg.cristalix.wada.component.tycoonplate.event.PlayerTycoonPlateCollisionEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerTycoonPlateCollisionSellEventListener implements Listener {

    private static final String KEY = "sell-zone";

    private final AlienService alienService;

    public PlayerTycoonPlateCollisionSellEventListener(AlienService alienService) {
        this.alienService = alienService;
    }

    @EventHandler
    public void onEvent(PlayerTycoonPlateCollisionEvent event) {
        TycoonPlate plate = event.getPlate();
        if (!plate.getMetadata(KEY, false)) return;

        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        alienService.sellResources(simulatorPlayer);
    }

}
