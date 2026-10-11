package dev.matswuuu.simulator.alien.mine.listener;

import dev.matswuuu.simulator.alien.mine.recycler.OreRecyclingService;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import gg.cristalix.wada.component.tycoonplate.data.TycoonPlate;
import gg.cristalix.wada.component.tycoonplate.event.PlayerTycoonPlateCollisionEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerTycoonPlateCollisionOreInoutEventListener implements Listener {

    private final OreRecyclingService oreRecyclingService;

    public PlayerTycoonPlateCollisionOreInoutEventListener(OreRecyclingService oreRecyclingService) {
        this.oreRecyclingService = oreRecyclingService;
    }

    @EventHandler
    public void onEvent(PlayerTycoonPlateCollisionEvent event) {
        TycoonPlate plate = event.getPlate();
        if (!plate.getMetadata(OreService.INPUT_ZONE, false)) return;

        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        oreRecyclingService.addInputOres(simulatorPlayer);
    }

}
