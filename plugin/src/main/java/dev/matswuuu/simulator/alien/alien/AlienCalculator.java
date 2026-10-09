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

    public BigNumber productionPerSecond(AlienSimulatorPlayer simulatorPlayer,
                                         Alien alien) {
        BigNumber productionAmount = simulatorPlayer.getStatValue(AlienStat.PRODUCTION_AMOUNT).copy().add(1);
        int rebirth = simulatorPlayer.getRebirth();

        BigNumber base = alien.getProductionAmount().copy()
                .multiply(Math.pow(2.2, alien.getTier() - 1))
                .multiply(Math.pow(1.1, rebirth));
        BigNumber a = base.multiply(productionAmount);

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

    public BigNumber moneyPerSecond(AlienSimulatorPlayer simulatorPlayer) {
        BigNumber total = new BigNumber();
        simulatorPlayer.getFactorySlots().values().stream()
                .map(FactorySlot::getAlien)
                .filter(Objects::nonNull)
                .map(alien -> moneyPerSecond(simulatorPlayer, alien))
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
