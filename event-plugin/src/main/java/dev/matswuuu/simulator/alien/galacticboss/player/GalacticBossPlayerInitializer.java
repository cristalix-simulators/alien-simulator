package dev.matswuuu.simulator.alien.galacticboss.player;

import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossPlayerMetadata;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.hud.data.HotBarLine;
import org.bukkit.entity.Player;

import java.util.UUID;

public class GalacticBossPlayerInitializer extends EventPlayerInitializer<GalacticBossPlayer> {

    public GalacticBossPlayerInitializer(EventWorldService worldService,
                                         ResourcePackService resourcePackService,
                                         VisualObjectService visualObjectService) {
        super(AlienSimulatorPlayerInitializer.BIND_CATEGORY, worldService, resourcePackService, visualObjectService);
    }

    @Override
    public GalacticBossPlayer createPlayer(UUID playerId) {
        return new GalacticBossPlayer(playerId);
    }

    @Override
    public EventPlayerMetadata getPlayerMetadata(Player player) {
        GalacticBossPlayerMetadata playerMetadata = new GalacticBossPlayerMetadata();
        playerMetadata.setBaseFrom(player);
        return playerMetadata;
    }

}
