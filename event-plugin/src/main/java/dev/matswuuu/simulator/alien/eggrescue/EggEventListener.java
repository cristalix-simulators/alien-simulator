package dev.matswuuu.simulator.alien.eggrescue;

import dev.matswuuu.simulator.alien.eggrescue.player.EggRescuePlayer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class EggEventListener implements Listener {

    private final EggService eggService;

    public EggEventListener(EggService eggService) {
        this.eggService = eggService;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        eggService.getEgg(event.getClickedBlock()).ifPresent(egg -> {
            if (egg.getNextRespawn() > 0) return;

            Player player = event.getPlayer();
            EggRescuePlayer eventPlayer = player.getBungeePlayer();
            if (eventPlayer.hasEgg()) return;

            eventPlayer.setCurrentEgg(egg);

            for (int i = 0; i < 9; i++) {
                player.getInventory().setItem(i, egg.getDefinition().getItemStack().getItemStack());
            }

            egg.setNextRespawn(System.currentTimeMillis() + egg.getDefinition().getRespawnInterval().toMillis());
            eggService.removeEgg(event.getClickedBlock());
            eggService.indicateEggInputZone(player);
        });
    }

}
