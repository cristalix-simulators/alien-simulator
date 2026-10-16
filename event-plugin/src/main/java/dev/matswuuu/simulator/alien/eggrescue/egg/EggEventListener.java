package dev.matswuuu.simulator.alien.eggrescue.egg;

import dev.matswuuu.simulator.alien.eggrescue.player.EggRescuePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class EggEventListener implements Listener {

    private final EggService eggService;

    public EggEventListener(EggService eggService) {
        this.eggService = eggService;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getClickedBlock() == null) return;

        Player player = event.getPlayer();
        EggRescuePlayer eventPlayer = player.getBungeePlayer();
        eggService.getEgg(event.getClickedBlock())
                .ifPresent(egg -> eggService.giveEgg(eventPlayer, egg));
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        EggRescuePlayer eventPlayer = player.getBungeePlayer();
        if (eventPlayer != null) {
            eggService.removeEgg(eventPlayer);
        }
    }

}
