package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.zone.ZoneIntersectionListener;
import dev.matswuuu.world.zone.WorldZone;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class AlienMergeZoneIntersectionListener extends ZoneIntersectionListener<AlienSimulatorPlayer> {

    private static final String ZONE = "merge-zone";
    private final HudService hudService;
    private final Set<WorldZone> zones;

    public AlienMergeZoneIntersectionListener(HudService hudService,
                                              SimulatorWorldService worldService) {
        this.hudService = hudService;
        this.zones = worldService.getWorlds().stream()
                .map(simulatorWorld -> simulatorWorld.getMap().getZone(ZONE))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isIntersecting(AlienSimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        Location location = player.getLocation();
        return zones.stream().anyMatch(zone -> zone.contains(location));
    }

    @Override
    public void onEnter(AlienSimulatorPlayer simulatorPlayer) {
        hudService.setHudInfo(simulatorPlayer, null, "§aНажмите §rЛКМ \uE3FE§a по пришельцу в слоте, чтобы объединить его с подходящим пришельцем");
    }

    @Override
    public void onExit(AlienSimulatorPlayer simulatorPlayer) {
        hudService.removeHudInfo(simulatorPlayer);
    }

}
