package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@UtilityClass
public class AlienCalculator {

    /**
     * Base production without the double-proc: alien amount scaled by tier,
     * rebirth and the player's production-amount stat. No randomness involved.
     */
    private BigNumber basePerSecond(AlienSimulatorPlayer simulatorPlayer,
                                    Alien alien) {
        BigNumber productionAmount = simulatorPlayer.getStatValue(AlienStat.PRODUCTION_AMOUNT).copy().add(1);
        int rebirth = simulatorPlayer.getRebirth();

        BigNumber base = alien.getProductionAmount().copy()
                .multiply(Math.pow(2.2, alien.getTier() - 1))
                .multiply(Math.pow(1.1, rebirth));
        return base.multiply(productionAmount);
    }

    /**
     * Expected production per second: base * (1 + doubleChance).
     * Deterministic - use for offline income, money bags and stats UI.
     */
    public BigNumber expectedPerSecond(AlienSimulatorPlayer simulatorPlayer,
                                       Alien alien) {
        double chance = simulatorPlayer.getStatValue(AlienStat.DOUBLE_CHANCE).toDouble();
        return basePerSecond(simulatorPlayer, alien).multiply(1.0 + Math.clamp(chance, 0, 1));
    }

    public BigNumber expectedPerSecond(AlienSimulatorPlayer simulatorPlayer) {
        BigNumber total = new BigNumber();
        simulatorPlayer.getFactorySlots().values().stream()
                .map(FactorySlot::getAlien)
                .filter(Objects::nonNull)
                .map(alien -> expectedPerSecond(simulatorPlayer, alien))
                .forEach(total::add);
        return total;
    }

    /**
     * Live-tick production with a single double-proc roll per alien per tick.
     * Only the live production tick may use randomness.
     */
    public BigNumber productionPerSecond(AlienSimulatorPlayer simulatorPlayer,
                                         Alien alien) {
        BigNumber a = basePerSecond(simulatorPlayer, alien);

        BigNumber doubleChance = simulatorPlayer.getStatValue(AlienStat.DOUBLE_CHANCE);
        boolean applyDouble = ThreadLocalRandom.current().nextDouble() < doubleChance.toDouble();

        return a.multiply(1 + (applyDouble ? 1 : 0));
    }

    public BigNumber productionPerSecond(AlienSimulatorPlayer simulatorPlayer) {
        BigNumber total = new BigNumber();
        simulatorPlayer.getFactorySlots().values().stream()
                .map(FactorySlot::getAlien)
                .filter(Objects::nonNull)
                .map(alien -> productionPerSecond(simulatorPlayer, alien))
                .forEach(total::add);
        return total;
    }

    public BigNumber moneyPerSecond(AlienSimulatorPlayer simulatorPlayer, Alien alien) {
        BigNumber money = simulatorPlayer.getStatValue(AlienStat.MONEY).copy().add(1);
        return productionPerSecond(simulatorPlayer, alien).multiply(money);
    }

    /**
     * Expected money per second: expected ethereum production converted to money.
     * Deterministic - use for money-bag previews and grants.
     */
    public BigNumber expectedMoneyPerSecond(AlienSimulatorPlayer simulatorPlayer, Alien alien) {
        BigNumber money = simulatorPlayer.getStatValue(AlienStat.MONEY).copy().add(1);
        return expectedPerSecond(simulatorPlayer, alien).multiply(money);
    }

    public BigNumber moneyPerSecond(AlienSimulatorPlayer simulatorPlayer) {
        BigNumber total = new BigNumber();
        simulatorPlayer.getFactorySlots().values().stream()
                .map(FactorySlot::getAlien)
                .filter(Objects::nonNull)
                .map(alien -> moneyPerSecond(simulatorPlayer, alien))
                .forEach(total::add);
        return total;
    }

    public BigNumber expectedMoneyPerSecond(AlienSimulatorPlayer simulatorPlayer) {
        BigNumber total = new BigNumber();
        simulatorPlayer.getFactorySlots().values().stream()
                .map(FactorySlot::getAlien)
                .filter(Objects::nonNull)
                .map(alien -> expectedMoneyPerSecond(simulatorPlayer, alien))
                .forEach(total::add);
        return total;
    }

    public BigNumber money(AlienSimulatorPlayer simulatorPlayer,
                           BigNumber ethereum) {
        BigNumber money = simulatorPlayer.getStatValue(AlienStat.MONEY).copy().add(1);
        return ethereum.copy()
                .multiply(money);
    }

}
