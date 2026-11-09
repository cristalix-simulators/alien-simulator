package dev.matswuuu.simulator.alien.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.rebirth.RebornHandler;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;

public class AlienRebornHandler extends RebornHandler<AlienSimulatorPlayer> {

    private final IncubatorService incubatorService;
    private final AlienSimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;
    private final ConfigSupplier<GameResourceConfig> resourceConfig;
    private final AlienProductionStatsService productionStatsService;

    public AlienRebornHandler(ConfigSupplier<RebirthConfig> rebirthConfig,
                              IncubatorService incubatorService,
                              AlienSimulatorPlayerService playerService,
                              GameObjectService gameObjectService,
                              ConfigSupplier<GameResourceConfig> resourceConfig,
                              AlienProductionStatsService productionStatsService) {
        super(rebirthConfig);
        this.incubatorService = incubatorService;
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
        this.resourceConfig = resourceConfig;
        this.productionStatsService = productionStatsService;
    }

    @Override
    public void onReborn(AlienSimulatorPlayer simulatorPlayer,
                         RebirthLevelProperties rebirthLevel) {
        super.onReborn(simulatorPlayer, rebirthLevel);

        simulatorPlayer.requireResource("money").setValue(BigNumber.ZERO);
        simulatorPlayer.requireResource("ethereum").setValue(BigNumber.ZERO);

        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        inventory.getItems(AlienEgg.class).forEach(egg -> playerService.takeItem(simulatorPlayer, egg));
        inventory.getItems(Alien.class).forEach(alien -> playerService.takeItem(simulatorPlayer, alien));

        resourceConfig.get().getInitialResources().forEach((itemName, quantity) -> {
            GameResource resource = gameObjectService.create(itemName);
            resource.setValue(new BigNumber(quantity));
            simulatorPlayer.addResource(resource);
        });

        simulatorPlayer.getIncubatorSlots().values().forEach(slot -> {
            slot.setAlien(null);
            slot.setEgg(null);
        });
        simulatorPlayer.getFactorySlots().values().forEach(slot -> slot.setAlien(null));
        simulatorPlayer.getAutoIncubatorSlots().values().forEach(slot -> {
            slot.setInputEggs(new ArrayList<>());
            slot.setEgg(null);
            slot.setOutputAliens(new ArrayList<>());
        });

        simulatorPlayer.getAutoGrowers().values().forEach(autoGrower -> {
            autoGrower.setInputEggs(new ArrayList<>());
            autoGrower.setOutputAliens(new ArrayList<>());
            autoGrower.setUsedSlots(new HashMap<>());
        });

        Collection<Slot> slots = new HashSet<>(simulatorPlayer.getIncubatorSlots().values());
        slots.addAll(simulatorPlayer.getFactorySlots().values());
        slots.addAll(simulatorPlayer.getAutoIncubatorSlots().values());
        incubatorService.updateSlots(simulatorPlayer, slots);

        if (productionStatsService != null) {
            productionStatsService.invalidate(simulatorPlayer.getId());
        }
    }

}
