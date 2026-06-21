package dev.matswuuu.simulator.alien.incubator.listener.autogrower;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.util.LazyLoadingUtils;
import dev.matswuuu.simulator.game.GameObject;
import gg.cristalix.wada.component.structure.StructureManager;
import gg.cristalix.wada.component.structure.data.Structure;
import gg.cristalix.wada.component.structure.event.PlayerStructureClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.EventListener;
import java.util.List;
import java.util.Map;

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
