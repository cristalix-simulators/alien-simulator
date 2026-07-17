package dev.matswuuu.simulator.alien.mine.recycler;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerBarDefinition;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerProperties;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerRecipe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class OreRecyclingService {

    private final Map<UUID, OreRecyclerBar> bars = new HashMap<>();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final ConfigSupplier<OreConfig> oreConfig;

    public OreRecyclingService(VisualObjectService visualObjectService,
                               SimulatorWorldService worldService,
                               ConfigSupplier<OreConfig> oreConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.oreConfig = oreConfig;
        init(oreConfig.get());
    }

    private void init(OreConfig oreConfig) {
        OreRecyclerProperties recyclerProperties = oreConfig.getRecycler();
        for (OreRecyclerBarDefinition barDefinition : recyclerProperties.getBars()) {
            Location location = worldService.requireLocation(barDefinition.getLocation());
            OreRecyclerBar bar = new OreRecyclerBar(location);
            bar.setLocationAndRotation(location);
            bar.setSize(barDefinition.getSize());
            bar.setInputCountProvider(simulatorPlayer -> getTotalInputCount(simulatorPlayer.getOreRecycler()));
            bar.setOutputCountProvider(simulatorPlayer -> getTotalOutputCount(simulatorPlayer.getOreRecycler()));
            bar.setTotalProcessDurationProvider(simulatorPlayer -> getTotalProcessDuration(simulatorPlayer.getOreRecycler()));
            visualObjectService.addVisualObjects(bar);
            bars.put(bar.getId(), bar);
        }
    }

    private Optional<OreRecyclerRecipe> getRecipe(String inputItemName) {
        OreRecyclerProperties recyclerProperties = oreConfig.get().getRecycler();
        return recyclerProperties.getRecipes().stream()
                .filter(recipe -> recipe.getInputItemName().equals(inputItemName))
                .findFirst();
    }

    public void addInputOres(AlienSimulatorPlayer simulatorPlayer) {
        AlienPlayerInventory playerInventory = simulatorPlayer.getInventory();
        OreRecycler recycler = simulatorPlayer.getOreRecycler();
        for (RawOreItem rawOreItem : playerInventory.getItems(RawOreItem.class)) {
            recycler.addInputOre(rawOreItem);
            playerInventory.removeItem(rawOreItem);
        }

        visualObjectService.updateViewers(simulatorPlayer, bars.values());
    }

    private BigNumber getTotalInputCount(OreRecycler oreRecycler) {
        BigNumber count = new BigNumber();
        for (RawOreItem rawOreItem : oreRecycler.getInputItems().values()) {
            count.add(rawOreItem.getAmount());
        }
        return count;
    }

    private BigNumber getTotalOutputCount(OreRecycler oreRecycler) {
        BigNumber count = new BigNumber();
        for (RawOreItem rawOreItem : oreRecycler.getInputItems().values()) {
            getRecipe(rawOreItem.getName()).ifPresent(recipe ->
                    count.add(recipe.getOutputItemCount().copy().multiply(rawOreItem.getAmount()))
            );
        }
        return count;
    }

    private Duration getTotalProcessDuration(OreRecycler oreRecycler) {
        long millis = 0;
        for (RawOreItem rawOreItem : oreRecycler.getInputItems().values()) {
            OreRecyclerRecipe recipe = getRecipe(rawOreItem.getName()).orElse(null);
            if (recipe == null) continue;
            millis += (long) (recipe.getProcessDuration().toMillis() * rawOreItem.getAmount().toDouble());
        }
        return Duration.ofMillis(millis);
    }

}
