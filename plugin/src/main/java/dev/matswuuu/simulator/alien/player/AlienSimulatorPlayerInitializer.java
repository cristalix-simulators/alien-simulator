package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;

public class AlienSimulatorPlayerInitializer extends SimulatorPlayerInitializer<AlienSimulatorPlayer> {

    public AlienSimulatorPlayerInitializer(SimulatorWorldService worldService,
                                           ResourcePackService resourcePackService,
                                           GameObjectService gameObjectService,
                                           AuraService auraService,
                                           VisualObjectService visualObjectService,
                                           ConfigSupplier<GameResourceConfig> resourceConfig) {
        super(
                worldService,
                resourcePackService,
                gameObjectService,
                auraService,
                visualObjectService,
                resourceConfig
        );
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
