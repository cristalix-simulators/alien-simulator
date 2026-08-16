package dev.matswuuu.simulator.alien.meteorshower.player;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;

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

}
