package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionListener;
import dev.matswuuu.world.zone.WorldZone;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class AlienMergeZoneIntersectionListener extends ZoneIntersectionListener<AlienSimulatorPlayer> {

    public static final String ZONE = "merge-zone";
    private final HudService hudService;

    public AlienMergeZoneIntersectionListener(HudService hudService,
                                              WorldZone zone) {
        super(zone);
        this.hudService = hudService;
    }

    @Override
    public String getZoneName() {
        return zone.getName()
                + zone.getWorld().getUID()
                + zone.getCenter().getBlock().getBlockKey();
    }

    @Override
    public void onEnter(AlienSimulatorPlayer simulatorPlayer) {
        hudService.setHudInfo(simulatorPlayer, null, "§aНажмите §r\uE3FE ЛКМ §aпо пришельцу в слоте, чтобы объединить его с подходящим пришельцем");
    }

    @Override
    public void onExit(AlienSimulatorPlayer simulatorPlayer) {
        hudService.removeHudInfo(simulatorPlayer);
    }

}
