package dev.matswuuu.simulator.alien.event.galacticboss;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadataProvider;

public class GalacticBossPlayerMetadataProvider
        implements EventPlayerMetadataProvider<AlienSimulatorPlayer> {

    @Override
    public EventPlayerMetadata getMetadata(AlienSimulatorPlayer simulatorPlayer) {
        return new GalacticBossPlayerMetadata();
    }

}
