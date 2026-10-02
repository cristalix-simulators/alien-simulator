package dev.matswuuu.simulator.alien.event.meteorshower;

import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.EventPlayerMetadataProvider;

public class MeteorShowerPlayerMetadataProvider
        implements EventPlayerMetadataProvider<AlienSimulatorPlayer> {

    @Override
    public EventPlayerMetadata getMetadata(AlienSimulatorPlayer simulatorPlayer) {
        MeteorShowerPlayerMetadata playerMetadata = new MeteorShowerPlayerMetadata();

        OrePickaxe pickaxe = simulatorPlayer.getPickaxe();
        playerMetadata.setPickaxe(pickaxe == null ? null : pickaxe.getName());

        return playerMetadata;
    }

}
