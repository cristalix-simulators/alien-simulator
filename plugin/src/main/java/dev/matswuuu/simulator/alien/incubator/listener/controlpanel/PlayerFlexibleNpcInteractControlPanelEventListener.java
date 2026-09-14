package dev.matswuuu.simulator.alien.incubator.listener.controlpanel;

import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenu;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFlexibleNpcInteractControlPanelEventListener implements Listener {

    private static final String KEY = "controlPanelMenu";
    private final ControlPanelMenu controlPanelMenu;

    public PlayerFlexibleNpcInteractControlPanelEventListener(ControlPanelMenu controlPanelMenu) {
        this.controlPanelMenu = controlPanelMenu;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        FlexibleNPC npc = event.getNpc();
        if (!npc.hasMetadata(KEY)) return;

        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        controlPanelMenu.open(simulatorPlayer);
    }

}
