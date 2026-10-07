package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class AlienService {

    private final ConfigSupplier<AlienConfig> alienConfig;

    public AlienService(ConfigSupplier<AlienConfig> alienConfig) {
        this.alienConfig = alienConfig;
    }

    public void produceResources() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            produceResources(simulatorPlayer);
        }
    }

    private void produceResources(AlienSimulatorPlayer simulatorPlayer) {
        for (FactorySlot factorySlot : simulatorPlayer.getFactorySlots().values()) {
            Alien alien = factorySlot.getAlien();
            if (alien != null) {
                produceResources(simulatorPlayer, alien);
            }
        }
    }

    private void produceResources(AlienSimulatorPlayer simulatorPlayer, Alien alien) {
        BigNumber amount = simulatorPlayer.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT);
        boolean doubleAmount = simulatorPlayer.getStatValue(AlienStat.DOUBLE_CHANCE)
                .lessThan(ThreadLocalRandom.current().nextDouble());
        if (doubleAmount) {
            amount.multiply(2);
        }

        if (simulatorPlayer.hasPerk(AutoSellDonateProcessor.DONATE_ID)
                && simulatorPlayer.<AlienPlayerSettings>getSettings().isEnableAutoSell()) {
            sellResources(simulatorPlayer, amount);
        } else {
            simulatorPlayer.addResource("ethereum", amount);
        }
    }

    public void giveOfflineIncome(AlienSimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.hasPerk(OfflineIncomeDonateProcessor.DONATE_ID)) return;

        long now = System.currentTimeMillis();
        long offlineMillis = now - simulatorPlayer.getLastJoinTime();
        if (offlineMillis <= 0) return;

        double offlinePercent = alienConfig.get().getOfflineProductionPercent();
        long offlineSeconds = Math.floorDiv(offlineMillis, 1000);
        if (offlineSeconds <= 0) return;

        BigNumber totalPerSecond = new BigNumber();
        for (FactorySlot factorySlot : simulatorPlayer.getFactorySlots().values()) {
            Alien alien = factorySlot.getAlien();
            if (alien == null) continue;

            BigNumber amount = simulatorPlayer.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT);
            double doubleChance = simulatorPlayer.getStatValue(AlienStat.DOUBLE_CHANCE).toDouble();
            amount.multiply(2 - doubleChance);
            totalPerSecond.add(amount);
        }

        if (totalPerSecond.toDouble() <= 0) return;

        BigNumber income = totalPerSecond.copy()
                .multiply(offlineSeconds)
                .multiply(offlinePercent)
                .floor();
        if (income.toDouble() <= 0) return;

        GameResource ethereum = simulatorPlayer.addResource("ethereum", income);
        Notification notification = new Notification()
                .setMessage(
                        "§dОфлайн-доход§r: Вы получили %s §a%s§r эфира за §a%s§r".formatted(
                                ethereum.getTextDisplay().getText(),
                                income.getFormatted(),
                                TimeUtils.formatDuration(TimeUnit.MILLISECONDS, offlineMillis)
                        )
                )
                .setStoreInHistory(true);
        NotificationService.send(simulatorPlayer, notification);

        log.info("Offline income granted. playerId={}, seconds={}, amount={}",
                simulatorPlayer.getId(), offlineSeconds, income);
    }

    private void sellResources(AlienSimulatorPlayer simulatorPlayer, BigNumber value) {
        if (value.lessThan(new BigNumber(1))) return;
        simulatorPlayer.addResource("money", value);
    }

    public void sellResources(AlienSimulatorPlayer simulatorPlayer) {
        GameResource resource = simulatorPlayer.requireResource("ethereum");
        BigNumber value = resource.getValue();
        if (value.lessThan(new BigNumber(1))) return;

        sellResources(simulatorPlayer, value);

        GameResource money = simulatorPlayer.requireResource("money");
        NotificationService.send(simulatorPlayer,
                "Вы продали весь эфир за §r%s§a%s§r".formatted(money.getTextDisplay().getText(), value.getFormatted()));

        value.set(BigNumber.ZERO);
    }

    public Alien mergeAliens(Alien first, Alien second) {
        if (!canMerge(first, second)) return null;

        AlienConfig config = alienConfig.get();
        double statPercent = 1 + config.getAlienTierUpgradeStatPercent();
        double evolutionPercent = 1 + config.getEvolutionTierUpgradeStatPercent();

        Alien newAlien = new Alien();
        newAlien.setId(UUID.randomUUID());
        newAlien.setName(first.getName());
        newAlien.setDisplayName(first.getDisplayName());
        // Nothing normalizes a merged alien - it is built here rather than through the factory - so
        // every field the tooltip reads has to be carried over, not just the ones the factory happens
        // to fill in.
        newAlien.setDescription(first.getDescription());
        newAlien.setModelDisplay(first.getModelDisplay());
        newAlien.setRarity(first.getRarity());
        newAlien.setProductionAmount(first.getProductionAmount());
        newAlien.setTier(first.getTier() + 1);

        // The stats and evolutions collected below are copies. The inputs are only dropped from their
        // slots by the caller, so scaling an instance either of them still holds would scale a stat the
        // player can still reach - and the auto-merge loop merges repeatedly, which compounds it.
        Set<Stat> newStats = new LinkedHashSet<>(Stream.concat(first.getRawStats().stream(), second.getRawStats().stream())
                .map(Stat::copy)
                .collect(Collectors.toMap(
                        Stat::getName,
                        Function.identity(),
                        BinaryOperator.maxBy(Comparator.comparingDouble(Stat::getValue))
                ))
                .values()
        );
        for (Stat newStat : newStats) {
            newStat.setValue(newStat.getValue() * statPercent);
        }
        newAlien.setStats(newStats);

        // Same-named evolutions keep the stronger original stat set rather than whichever parent was
        // iterated first. Survivors are then trimmed to the merged alien's rarity limit, preferring
        // higher rarity, then a stronger original stat set, with the id as a stable tie-break.
        //
        // Selection happens before scaling: "original" means the untouched rolls carried by the
        // parents, so a later merge cannot make a weaker roll win through an earlier multiplier.
        Set<AlienEvolution> evolutions = new LinkedHashSet<>(Stream.concat(first.getEvolutions().stream(), second.getEvolutions().stream())
                .map(this::copyEvolution)
                .sorted(EVOLUTION_ORDER)
                .collect(Collectors.toMap(
                        AlienEvolution::getName,
                        Function.identity(),
                        (stronger, _) -> stronger,
                        LinkedHashMap::new
                ))
                .values().stream()
                .limit(getEvolutionsRange(newAlien.getRarity()).getMax())
                .toList());
        for (AlienEvolution evolution : evolutions) {
            for (Stat stat : evolution.getRawStats()) {
                stat.setValue(stat.getValue() * evolutionPercent);
            }
        }
        newAlien.setEvolutions(evolutions);
        return newAlien;
    }

    private static final Comparator<AlienEvolution> EVOLUTION_ORDER = Comparator
            .comparing(AlienEvolution::getRarity, Comparator.reverseOrder())
            .thenComparing(Comparator.comparingDouble(AlienService::evolutionStrength).reversed())
            .thenComparing(evolution -> String.valueOf(evolution.getId()));

    private static double evolutionStrength(AlienEvolution evolution) {
        double strength = 0;
        for (Stat stat : evolution.getRawStats()) {
            strength += stat.getValue();
        }
        return strength;
    }

    private AlienEvolution copyEvolution(AlienEvolution source) {
        AlienEvolution copy = new AlienEvolution();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setDisplayName(source.getDisplayName());
        copy.setRarity(source.getRarity());
        copy.setStats(source.getRawStats().stream()
                .map(Stat::copy)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        return copy;
    }

    public boolean canMerge(Alien first, Alien second) {
        if (!first.canMerge(second)) return false;
        return first.getTier() + 1 <= alienConfig.get().getMaxTier();
    }

    public int getMaxTier() {
        return alienConfig.get().getMaxTier();
    }

    public IntRange getEvolutionsRange(Rarity rarity) {
        return alienConfig.get().getMaxEvolutionsByRarity().getOrDefault(rarity, new IntRange());
    }

    public Set<AlienEvolutionDefinition> getEvolutions(Rarity rarity) {
        return alienConfig.get().getEvolutions().stream()
                .filter(evolution -> evolution.getRarity() == rarity)
                .collect(Collectors.toSet());
    }

    public AlienEvolutionDefinition pickRandomEvolution(Rarity rarity) {
        Set<AlienEvolutionDefinition> evolutions = getEvolutions(rarity);
        return new WeightedRandomPicker<>(evolutions, AlienEvolutionDefinition::getProbability).pick();
    }

}
