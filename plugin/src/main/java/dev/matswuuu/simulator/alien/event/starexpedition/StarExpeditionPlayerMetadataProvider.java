package dev.matswuuu.simulator.alien.event.starexpedition;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadataProvider;

public class StarExpeditionPlayerMetadataProvider
        implements EventPlayerMetadataProvider<AlienSimulatorPlayer> {

    @Override
    public EventPlayerMetadata getMetadata(AlienSimulatorPlayer simulatorPlayer) {
        return new StarExpeditionPlayerMetadata();
    }

}
