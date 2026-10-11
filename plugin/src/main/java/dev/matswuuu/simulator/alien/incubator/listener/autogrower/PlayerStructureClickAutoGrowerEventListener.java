package dev.matswuuu.simulator.alien.incubator.listener.autogrower;

import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import gg.cristalix.wada.component.structure.data.Structure;
import gg.cristalix.wada.component.structure.event.PlayerStructureClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerStructureClickAutoGrowerEventListener implements Listener {

    private static final String KEY = "auto-grower";
    private final AutoGrowerMenu autoGrowerMenu;

    public PlayerStructureClickAutoGrowerEventListener(AutoGrowerMenu autoGrowerMenu) {
        this.autoGrowerMenu = autoGrowerMenu;
    }

    @EventHandler
    public void onEvent(PlayerStructureClickEvent event) {
        Structure structure = event.getStructure();
        if (!structure.hasMetadata(KEY)) return;

        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = structure.getString(KEY);
        autoGrowerMenu.open(simulatorPlayer, worldId);
    }

}
