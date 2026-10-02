package dev.matswuuu.simulator.alien.meteorshower.player;

import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerPlayerMetadata;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import org.bukkit.entity.Player;

import java.util.UUID;

public class MeteorShowerPlayerInitializer extends EventPlayerInitializer<MeteorShowerPlayer> {

    public MeteorShowerPlayerInitializer(EventWorldService worldService,
                                         ResourcePackService resourcePackService,
                                         VisualObjectService visualObjectService) {
        super(AlienSimulatorPlayerInitializer.BIND_CATEGORY, worldService, resourcePackService, visualObjectService);
    }

    @Override
    public MeteorShowerPlayer createPlayer(UUID playerId) {
        return new MeteorShowerPlayer(playerId);
    }

    @Override
    public EventPlayerMetadata getPlayerMetadata(Player player) {
        MeteorShowerPlayerMetadata playerMetadata = new MeteorShowerPlayerMetadata();
        playerMetadata.setBaseFrom(player);
        return playerMetadata;
    }

}
