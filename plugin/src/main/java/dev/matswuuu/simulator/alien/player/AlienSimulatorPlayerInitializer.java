package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;

public class AlienSimulatorPlayerInitializer extends SimulatorPlayerInitializer<AlienSimulatorPlayer> {

    public AlienSimulatorPlayerInitializer(SimulatorWorldService worldService) {
        super(worldService);
    }

    @Override
    public void initializeData(AlienSimulatorPlayer simulatorPlayer) {
        super.initializeData(simulatorPlayer);
    }

    @Override
    public void initializePlayer(AlienSimulatorPlayer simulatorPlayer) {
        super.initializePlayer(simulatorPlayer);
    }

    @Override
    public void initializeMods(AlienSimulatorPlayer simulatorPlayer) {
        super.initializeMods(simulatorPlayer);
    }

}
