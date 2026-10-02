package dev.matswuuu.simulator.alien.starexpedition.player;

import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionPlayerMetadata;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import org.bukkit.entity.Player;

import java.util.UUID;

public class StarExpeditionPlayerInitializer extends EventPlayerInitializer<StarExpeditionPlayer> {

    public StarExpeditionPlayerInitializer(EventWorldService worldService,
                                           ResourcePackService resourcePackService,
                                           VisualObjectService visualObjectService) {
        super(AlienSimulatorPlayerInitializer.BIND_CATEGORY, worldService, resourcePackService, visualObjectService);
    }

    @Override
    public StarExpeditionPlayer createPlayer(UUID playerId) {
        return new StarExpeditionPlayer(playerId);
    }

    @Override
    public EventPlayerMetadata getPlayerMetadata(Player player) {
        StarExpeditionPlayerMetadata playerMetadata = new StarExpeditionPlayerMetadata();
        playerMetadata.setBaseFrom(player);
        return playerMetadata;
    }

}
