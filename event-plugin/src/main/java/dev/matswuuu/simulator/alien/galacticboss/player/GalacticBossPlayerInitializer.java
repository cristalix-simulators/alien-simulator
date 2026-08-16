package dev.matswuuu.simulator.alien.galacticboss.player;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;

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

}
