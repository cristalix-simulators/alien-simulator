package dev.matswuuu.simulator.alien.mine.listener;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecyclingService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.notification.NotificationService;
import gg.cristalix.wada.common.world.collision.data.CollisionState;
import gg.cristalix.wada.component.zone.data.Zone;
import gg.cristalix.wada.component.zone.event.PlayerZoneCollisionEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerZoneCollisionAfkEventListener implements Listener {

    private final OreRecyclingService oreRecyclingService;
    private final ConfigSupplier<OreConfig> oreConfig;

    public PlayerZoneCollisionAfkEventListener(OreRecyclingService oreRecyclingService,
                                               ConfigSupplier<OreConfig> oreConfig) {
        this.oreRecyclingService = oreRecyclingService;
        this.oreConfig = oreConfig;
    }

    @EventHandler
    public void onEvent(PlayerZoneCollisionEvent event) {
        Zone zone = event.getZone();
        if (!zone.getMetadata(OreService.AFK_ZONE, false)) return;

        Player player = event.getPlayer();
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (event.getState() == CollisionState.JOIN) {
            oreRecyclingService.addAfkZonePlayer(simulatorPlayer.getId());
            double multiplier = oreConfig.get().getRecycler().getAfkSpeedMultiplier();
            NotificationService.send(simulatorPlayer, "§aВы вошли в §6§lАФК-зону§r§a. §aПока Вы находитесь в ней, переработчик руды работает на §e§l%s%%§r§f быстрее",
                    (int) ((multiplier - 1) * 100));
        } else if (event.getState() == CollisionState.LEAVE) {
            oreRecyclingService.removeAfkZonePlayer(simulatorPlayer.getId());
        }
    }

}
