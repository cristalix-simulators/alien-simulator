package dev.matswuuu.simulator.alien.mine.recycler;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerBarDefinition;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerProperties;
import dev.matswuuu.simulator.alien.mine.config.recycler.OreRecyclerRecipe;
import dev.matswuuu.simulator.alien.mine.donate.OfflineRecyclerDonateProcessor;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.alien.requirement.config.RecycleOreRequirement;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.util.SoundUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
public class OreRecyclingService {

    private final Map<UUID, OreRecyclerBar> bars = new HashMap<>();
    private final Set<UUID> afkZonePlayers = new HashSet<>();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final AlienSimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;
    private final ConfigSupplier<OreConfig> oreConfig;
    private final RequirementService requirementService;

    public OreRecyclingService(VisualObjectService visualObjectService,
                               SimulatorWorldService worldService,
                               AlienSimulatorPlayerService playerService,
                               GameObjectService gameObjectService,
                               ConfigSupplier<OreConfig> oreConfig,
                               RequirementService requirementService) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
        this.oreConfig = oreConfig;
        this.requirementService = requirementService;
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
            bar.setTotalProcessDurationProvider(simulatorPlayer -> getTotalProcessDuration(simulatorPlayer, simulatorPlayer.getOreRecycler()));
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

        boolean timerChanged = false;
        if (recycler.getLastProcessTime() > 0) {
            long gap = now - recycler.getLastProcessTime();
            if (gap > 2000) {
                recycler.setRecyclingStartTime(recycler.getRecyclingStartTime() + gap);
                if (recycler.getNextRecycleTime() > 0) {
                    recycler.setNextRecycleTime(recycler.getNextRecycleTime() + gap);
                }
                timerChanged = true;
            }
        }
        recycler.setLastProcessTime(now);

        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        Map.Entry<String, RawOreItem> first = recycler.getInputItems().entrySet().iterator().next();
        String inputItemName = first.getKey();

        Optional<OreRecyclerRecipe> recipe = getRecipe(inputItemName);
        if (recipe.isEmpty()) return false;

        OreRecyclerRecipe oreRecyclerRecipe = recipe.get();

        if (recycler.getNextRecycleTime() == 0) {
            long startTime = recycler.getRecyclingStartTime();
            if (startTime == 0) {
                startTime = now;
                recycler.setRecyclingStartTime(startTime);
            }
            recycler.setNextRecycleTime(startTime + getProcessDurationMillis(oreRecyclerRecipe, simulatorPlayer.getId()));
            return true;
        }

        long elapsedCycleEnd = recycler.getNextRecycleTime();
        if (now < elapsedCycleEnd) return timerChanged;

        recycler.decrementInputOre(inputItemName);

        if (isRecycleSuccessful(first.getValue())) {
            String outputItemName = oreRecyclerRecipe.getOutputItemName();
            BigNumber outputCount = oreRecyclerRecipe.getOutputItemCount().floor();
            Optional<Evolite> existingEvolite = playerInventory.getItem(outputItemName);
            if (existingEvolite.isPresent()) {
                Evolite evolite = existingEvolite.get();
                evolite.setQuantity(evolite.getQuantity().add(outputCount));
            } else {
                Evolite evolite = gameObjectService.create(outputItemName);
                evolite.setQuantity(outputCount);
                playerService.addItem(simulatorPlayer, evolite);
            }

            log.info("Ore recycled. playerId={}, input={}, output={}",
                    simulatorPlayer.getId(), inputItemName, outputItemName);

            requirementService.callListeners(
                    simulatorPlayer,
                    RecycleOreRequirement.class,
                    new RequirementListener.Context(Map.of(
                            RecycleOreRequirement.QUANTITY, outputCount
                    ))
            );
            SoundUtils.play(simulatorPlayer.getPlayer(), oreConfig.get().getSuccessRecycleSound());
        } else {
            log.info("Ore recycling failed. playerId={}, input={}",
                    simulatorPlayer.getId(), inputItemName);
        }

        if (!recycler.hasInputOres()) {
            return true;
        }

        String nextInputItemName = recycler.getInputItems().entrySet().iterator().next().getKey();
        OreRecyclerRecipe nextRecipe = getRecipe(nextInputItemName).orElse(oreRecyclerRecipe);
        long processDurationMillis = getProcessDurationMillis(nextRecipe, simulatorPlayer.getId());
        recycler.setNextRecycleTime(elapsedCycleEnd + processDurationMillis);
        return true;
    }

    private boolean isRecycleSuccessful(RawOreItem inputOre) {
        double recycleProbability = Math.min(1.0, Math.max(0.0, inputOre.getRecycleProbability()));
        return ThreadLocalRandom.current().nextDouble() < recycleProbability;
    }

    private long rollSuccessfulRecycles(RawOreItem inputOre, long attempts) {
        double recycleProbability = Math.min(1.0, Math.max(0.0, inputOre.getRecycleProbability()));
        if (attempts <= 0 || recycleProbability <= 0.0) return 0;
        if (recycleProbability >= 1.0) return attempts;
        long successes = 0;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (long i = 0; i < attempts; i++) {
            if (random.nextDouble() < recycleProbability) successes++;
        }
        return successes;
    }

    private Optional<OreRecyclerRecipe> getRecipe(String inputItemName) {
        OreRecyclerProperties recyclerProperties = oreConfig.get().getRecycler();
        return recyclerProperties.getRecipes().stream()
                .filter(recipe -> recipe.getInputItemName().equals(inputItemName))
                .findFirst();
    }

    public void giveOfflineRecyclerOres(AlienSimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.getPurchasedDonate().containsKey(OfflineRecyclerDonateProcessor.DONATE_ID)) return;

        long now = System.currentTimeMillis();
        long offlineMillis = now - simulatorPlayer.getLastJoinTime();
        if (offlineMillis <= 0) return;

        double offlinePercent = oreConfig.get().getOfflineRecyclingPercent();
        OreRecycler recycler = simulatorPlayer.getOreRecycler();
        if (!recycler.hasInputOres()) return;

        BigNumber totalOutput = BigNumber.ZERO;

        for (Map.Entry<String, RawOreItem> entry : recycler.getInputItems().entrySet()) {
            String inputItemName = entry.getKey();
            RawOreItem inputOre = entry.getValue();

            Optional<OreRecyclerRecipe> recipe = getRecipe(inputItemName);
            if (recipe.isEmpty()) continue;

            OreRecyclerRecipe oreRecyclerRecipe = recipe.get();
            long processDurationMillis = oreRecyclerRecipe.getProcessDuration().toMillis();
            if (processDurationMillis <= 0) continue;

            double cycles = Math.floor((double) offlineMillis / processDurationMillis);
            double cyclesToProcess = Math.min(cycles, inputOre.getQuantity().toDouble());
            long consumedInput = (long) Math.floor(cyclesToProcess * offlinePercent);
            if (consumedInput <= 0) continue;

            long successfulRecycles = rollSuccessfulRecycles(inputOre, consumedInput);
            recycler.decrementInputOre(inputItemName, consumedInput);
            if (successfulRecycles <= 0) {
                log.info("Offline recycler ores failed. playerId={}, input={}, consumed={}",
                        simulatorPlayer.getId(), inputItemName, consumedInput);
                continue;
            }

            BigNumber outputCount = oreRecyclerRecipe.getOutputItemCount()
                    .multiply(successfulRecycles)
                    .floor();

            SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
            Optional<Evolite> existingEvolite = playerInventory.getItem(oreRecyclerRecipe.getOutputItemName());
            Evolite evolite;
            if (existingEvolite.isPresent()) {
                evolite = existingEvolite.get();
                evolite.setQuantity(evolite.getQuantity().add(outputCount));
            } else {
                evolite = gameObjectService.create(oreRecyclerRecipe.getOutputItemName());
                evolite.setQuantity(outputCount);
                playerService.addItem(simulatorPlayer, evolite);
            }
            totalOutput = totalOutput.add(outputCount);
            log.info("Offline recycler ores granted. playerId={}, input={}, consumed={}, output={}",
                    simulatorPlayer.getId(), inputItemName, consumedInput, outputCount);
        }

        if (totalOutput.greaterThan(BigNumber.ZERO)) {
            Notification notification = new Notification()
                    .setMessage(
                            SimulatorI18n.of(AlienI18n.OFFLINE_RECYCLING,
                                    totalOutput.getFormatted(),
                                    TimeUtils.formatDuration(TimeUnit.MILLISECONDS, offlineMillis)
                            )
                    )
                    .setStoreInHistory(true);
            NotificationService.send(simulatorPlayer, notification);
        }
    }

    private long getProcessDurationMillis(OreRecyclerRecipe recipe, UUID playerId) {
        long processDurationMillis = recipe.getProcessDuration().toMillis();
        if (afkZonePlayers.contains(playerId)) {
            double multiplier = oreConfig.get().getRecycler().getAfkSpeedMultiplier();
            if (multiplier > 0) {
                processDurationMillis = (long) (processDurationMillis / multiplier);
            }
        }
        return processDurationMillis;
    }

    private double getAfkMultiplier(UUID playerId) {
        if (!afkZonePlayers.contains(playerId)) return 1.0;
        double multiplier = oreConfig.get().getRecycler().getAfkSpeedMultiplier();
        return multiplier > 0 ? multiplier : 1.0;
    }

    public void addAfkZonePlayer(UUID playerId) {
        afkZonePlayers.add(playerId);
        refreshBar(playerId);
    }

    public void removeAfkZonePlayer(UUID playerId) {
        afkZonePlayers.remove(playerId);
        refreshBar(playerId);
    }

    private void refreshBar(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) return;

        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (!simulatorPlayer.getOreRecycler().hasInputOres()) return;
        visualObjectService.updateViewers(simulatorPlayer, bars.values());
    }

    public void addInputOres(AlienSimulatorPlayer simulatorPlayer) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        OreRecycler recycler = simulatorPlayer.getOreRecycler();
        List<RawOreItem> ores = playerInventory.getItems(RawOreItem.class);

        for (RawOreItem rawOreItem : ores) {
            recycler.addInputOre(rawOreItem);
            playerService.takeItem(simulatorPlayer, rawOreItem);
            log.info("Player added ore to recycler. playerId={}, ore={}, amount={}",
                    simulatorPlayer.getId(), rawOreItem.getName(), rawOreItem.getQuantity());
        }

        if (!ores.isEmpty()) {
            visualObjectService.updateViewers(simulatorPlayer, bars.values());
            SoundUtils.play(simulatorPlayer.getPlayer(), oreConfig.get().getAddInputOresSound());
        }
    }

    private BigNumber getTotalInputCount(OreRecycler oreRecycler) {
        return oreRecycler.getInputItems().values().stream()
                .map(RawOreItem::getQuantity)
                .reduce(BigNumber.ZERO, BigNumber::add);
    }

    private BigNumber getTotalOutputCount(OreRecycler oreRecycler) {
        BigNumber count = BigNumber.ZERO;
        for (RawOreItem rawOreItem : oreRecycler.getInputItems().values()) {
            Optional<OreRecyclerRecipe> recipe = getRecipe(rawOreItem.getName());
            if (recipe.isPresent()) {
                count = count.add(recipe.get().getOutputItemCount().multiply(rawOreItem.getQuantity()));
            }
        }
        return count;
    }

    private Duration getTotalProcessDuration(AlienSimulatorPlayer simulatorPlayer, OreRecycler oreRecycler) {
        if (!oreRecycler.hasInputOres() || oreRecycler.getRecyclingStartTime() == 0) {
            return Duration.ZERO;
        }

        double multiplier = getAfkMultiplier(simulatorPlayer.getId());

        long remainingBaseMillis = 0;
        String currentInputName = null;
        for (Map.Entry<String, RawOreItem> entry : oreRecycler.getInputItems().entrySet()) {
            if (currentInputName == null) currentInputName = entry.getKey();
            OreRecyclerRecipe recipe = getRecipe(entry.getKey()).orElse(null);
            if (recipe == null) continue;
            remainingBaseMillis += (long) (recipe.getProcessDuration().toMillis() * entry.getValue().getQuantity().toDouble());
        }

        if (oreRecycler.getNextRecycleTime() == 0 || currentInputName == null) {
            return Duration.ofMillis((long) (remainingBaseMillis / multiplier));
        }

        OreRecyclerRecipe currentRecipe = getRecipe(currentInputName).orElse(null);
        if (currentRecipe == null) {
            return Duration.ofMillis((long) (remainingBaseMillis / multiplier));
        }

        long currentBaseMillis = currentRecipe.getProcessDuration().toMillis();
        long remainingAfterCurrentBase = Math.max(0, remainingBaseMillis - currentBaseMillis);
        long endTime = oreRecycler.getNextRecycleTime() + (long) (remainingAfterCurrentBase / multiplier);
        long totalMillis = Math.max(0, endTime - oreRecycler.getRecyclingStartTime());
        return Duration.ofMillis(totalMillis);
    }

}
