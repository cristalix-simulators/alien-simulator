package dev.matswuuu.simulator.alien.event.eggrescue;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadataProvider;

public class EggRescuePlayerMetadataProvider
        implements EventPlayerMetadataProvider<AlienSimulatorPlayer> {

    @Override
    public EventPlayerMetadata getMetadata(AlienSimulatorPlayer simulatorPlayer) {
        return new EggRescuePlayerMetadata();
    }

}
