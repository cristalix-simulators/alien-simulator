package dev.matswuuu.simulator.alien.eggrescue.player;

import dev.matswuuu.simulator.alien.event.eggrescue.EggRescuePlayerMetadata;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import org.bukkit.entity.Player;

import java.util.UUID;

public class EggRescuePlayerInitializer extends EventPlayerInitializer<EggRescuePlayer> {

    public EggRescuePlayerInitializer(EventWorldService worldService,
                                      ResourcePackService resourcePackService,
                                      VisualObjectService visualObjectService) {
        super(AlienSimulatorPlayerInitializer.BIND_CATEGORY, worldService, resourcePackService, visualObjectService);
    }

    @Override
    public EggRescuePlayer createPlayer(UUID playerId) {
        return new EggRescuePlayer(playerId);
    }

    @Override
    public EventPlayerMetadata getPlayerMetadata(Player player) {
        EggRescuePlayerMetadata playerMetadata = new EggRescuePlayerMetadata();
        playerMetadata.setBaseFrom(player);
        return playerMetadata;
    }

}
