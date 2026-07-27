package dev.matswuuu.simulator.alien.mine.recycler;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerBarDefinition;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerProperties;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerRecipe;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class OreRecyclingService {

    private final Map<UUID, OreRecyclerBar> bars = new HashMap<>();
    private final Set<UUID> afkZonePlayers = new HashSet<>();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final AlienSimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;
    private final ConfigSupplier<OreConfig> oreConfig;

    public OreRecyclingService(VisualObjectService visualObjectService,
                               SimulatorWorldService worldService,
                               AlienSimulatorPlayerService playerService,
                               GameObjectService gameObjectService,
                               ConfigSupplier<OreConfig> oreConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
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
            bar.setRecyclingStartTimeProvider(simulatorPlayer -> simulatorPlayer.getOreRecycler().getRecyclingStartTime());
            visualObjectService.addVisualObjects(bar);
            bars.put(bar.getId(), bar);
        }
    }

    public void processRecycling() {
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            if (processRecycling(simulatorPlayer, now)) {
                visualObjectService.updateViewers(simulatorPlayer, bars.values());
            }
        }
    }

    private boolean processRecycling(AlienSimulatorPlayer simulatorPlayer, long now) {
        OreRecycler recycler = simulatorPlayer.getOreRecycler();
        if (!recycler.hasInputOres()) return false;

        if (recycler.getLastProcessTime() > 0) {
            long gap = now - recycler.getLastProcessTime();
            if (gap > 2000) {
                recycler.setRecyclingStartTime(recycler.getRecyclingStartTime() + gap);
            }
        }
        recycler.setLastProcessTime(now);

        if (now < recycler.getNextRecycleTime()) return false;

        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        Map.Entry<String, RawOreItem> first = recycler.getInputItems().entrySet().iterator().next();
        String inputItemName = first.getKey();

        Optional<OreRecyclerRecipe> recipe = getRecipe(inputItemName);
        if (recipe.isEmpty()) return false;

        OreRecyclerRecipe oreRecyclerRecipe = recipe.get();
        recycler.decrementInputOre(inputItemName);

        String outputItemName = oreRecyclerRecipe.getOutputItemName();
        Optional<Evolite> existingEvolite = playerInventory.getItem(outputItemName);
        if (existingEvolite.isPresent()) {
            existingEvolite.get().getAmount().add(oreRecyclerRecipe.getOutputItemCount());
        } else {
            Evolite evolite = gameObjectService.create(outputItemName);
            evolite.setAmount(oreRecyclerRecipe.getOutputItemCount().copy());
            playerService.addItem(simulatorPlayer, evolite);
        }

        log.info("Ore recycled. playerId={}, input={}, output={}",
                simulatorPlayer.getId(), inputItemName, outputItemName);

        long processDurationMillis = oreRecyclerRecipe.getProcessDuration().toMillis();
        if (afkZonePlayers.contains(simulatorPlayer.getId())) {
            double multiplier = oreConfig.get().getRecycler().getAfkSpeedMultiplier();
            if (multiplier > 0) {
                processDurationMillis = (long) (processDurationMillis / multiplier);
            }
        }
        recycler.setNextRecycleTime(now + processDurationMillis);
        return true;
    }

    private Optional<OreRecyclerRecipe> getRecipe(String inputItemName) {
        OreRecyclerProperties recyclerProperties = oreConfig.get().getRecycler();
        return recyclerProperties.getRecipes().stream()
                .filter(recipe -> recipe.getInputItemName().equals(inputItemName))
                .findFirst();
    }

    public void addAfkZonePlayer(UUID playerId) {
        afkZonePlayers.add(playerId);
    }

    public void removeAfkZonePlayer(UUID playerId) {
        afkZonePlayers.remove(playerId);
    }

    public void addInputOres(AlienSimulatorPlayer simulatorPlayer) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        OreRecycler recycler = simulatorPlayer.getOreRecycler();
        List<RawOreItem> ores = playerInventory.getItems(RawOreItem.class);

        for (RawOreItem rawOreItem : ores) {
            recycler.addInputOre(rawOreItem);
            playerService.removeItem(simulatorPlayer, rawOreItem);
            log.info("Player added ore to recycler. playerId={}, ore={}, amount={}",
                    simulatorPlayer.getId(), rawOreItem.getName(), rawOreItem.getAmount());
        }

        if (!ores.isEmpty()) {
            visualObjectService.updateViewers(simulatorPlayer, bars.values());
        }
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
