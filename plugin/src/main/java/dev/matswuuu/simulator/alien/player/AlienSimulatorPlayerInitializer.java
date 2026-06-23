package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.game.PlayerService;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.statistic.IPlayerStatisticService;

public class AlienSimulatorPlayerInitializer extends SimulatorPlayerInitializer<AlienSimulatorPlayer> {

    private final PlayerService playerService;
    private final IncubatorService incubatorService;
    private final AutoGrowerService autoGrowerService;

    public AlienSimulatorPlayerInitializer(SimulatorWorldService worldService,
                                           ResourcePackService resourcePackService,
                                           StatService statService,
                                           GameObjectService gameObjectService,
                                           AuraService auraService,
                                           VisualObjectService visualObjectService,
                                           ConfigSupplier<GameResourceConfig> resourceConfig,
                                           PlayerService playerService,
                                           IncubatorService incubatorService,
                                           AutoGrowerService autoGrowerService) {
        super(
                worldService,
                resourcePackService,
                statService,
                gameObjectService,
                auraService,
                visualObjectService,
                resourceConfig
        );
        this.playerService = playerService;
        this.incubatorService = incubatorService;
        this.autoGrowerService = autoGrowerService;
    }

    @Override
    public void initializeData(AlienSimulatorPlayer simulatorPlayer) {
        super.initializeData(simulatorPlayer);

        AlienPlayerInventory playerInventory = simulatorPlayer.getInventory();
        playerService.initializeInventory(playerInventory);
        gameObjectService.normalize(playerInventory.getAliens());
        gameObjectService.normalize(playerInventory.getItems());

        incubatorService.initializeInitialSlots(simulatorPlayer);
        incubatorService.normalizeSlots(simulatorPlayer.getIncubatorSlots().values());
        autoGrowerService.initializeAutoGrowers(simulatorPlayer);
    }

    @Override
    public void initializePlayer(AlienSimulatorPlayer simulatorPlayer) {
        super.initializePlayer(simulatorPlayer);
        incubatorService.initializeSlots(simulatorPlayer, simulatorPlayer.getIncubatorSlots().values());
    }

    @Override
    public void initializeMods(AlienSimulatorPlayer simulatorPlayer) {
        super.initializeMods(simulatorPlayer);
    }

}
