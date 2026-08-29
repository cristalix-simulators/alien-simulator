package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.notification.Notification;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.util.TimeUtils;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.HashSet;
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

        simulatorPlayer.addResource("ethereum", amount);
    }

    public void giveOfflineIncome(AlienSimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.getPurchasedDonate().containsKey(OfflineIncomeDonateProcessor.DONATE_ID)) return;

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
                        "Офлайн-доход: Вы получили %s §a%s§r эфира за §a%s§r".formatted(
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

    public void sellResources(AlienSimulatorPlayer simulatorPlayer) {
        GameResource resource = simulatorPlayer.requireResource("ethereum");
        BigNumber value = resource.getValue();
        if (value.lessThan(new BigNumber(1))) return;

        GameResource money = simulatorPlayer.addResource("money", value);
        NotificationService.send(simulatorPlayer,
                "§7Вы продали весь эфир за §r%s§a%s§r".formatted(money.getTextDisplay().getText(), value.getFormatted()));

        value.set(BigNumber.ZERO);
    }

    public void mergeAliens(Alien first, Alien second) {
        if (!first.canMerge(second)) return;

        AlienConfig config = alienConfig.get();
        double evolutionPercent = 1 + config.getEvolutionTierUpgradeStatPercent();

        Alien newAlien = new Alien();
        newAlien.setId(UUID.randomUUID());
        newAlien.setName(first.getName());
        newAlien.setDisplayName(first.getDisplayName());
        newAlien.setModelDisplay(first.getModelDisplay());
        newAlien.setRarity(first.getRarity());
        newAlien.setProductionAmount(first.getProductionAmount());
        newAlien.setTier(first.getTier() + 1);

        Set<Stat> newStats = new HashSet<>(Stream.concat(first.getStats().stream(), second.getStats().stream())
                .collect(Collectors.toMap(
                        Stat::getName,
                        Function.identity(),
                        BinaryOperator.maxBy(
                                Comparator.comparingDouble(stat -> {
                                    if (stat instanceof FlatStat flatStat) {
                                        return flatStat.getValue();
                                    } else if (stat instanceof PercentStat percentStat) {
                                        return percentStat.getValue();
                                    }

                                    throw new IllegalStateException();
                                })
                        )
                ))
                .values()
        );
        newAlien.setStats(newStats);

        Set<AlienEvolution> evolutions = new HashSet<>(Stream.concat(first.getEvolutions().stream(), second.getEvolutions().stream())
                .collect(Collectors.toMap(
                        AlienEvolution::getName,
                        Function.identity(),
                        (existing, _) -> {
                            for (Stat stat : existing.getStats()) {
                                if (stat instanceof FlatStat flatStat) {
                                    flatStat.setValue(flatStat.getValue() * evolutionPercent);
                                } else if (stat instanceof PercentStat percentStat) {
                                    percentStat.setValue(percentStat.getValue() * evolutionPercent);
                                }
                            }
                            return existing;
                        }
                ))
                .values());
        newAlien.setEvolutions(evolutions);
    }

}
