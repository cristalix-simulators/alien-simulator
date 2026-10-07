package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

import java.util.Objects;

@UtilityClass
public class ProductionStatsCalculator {

    public BigNumber expectedPerSecond(AlienSimulatorPlayer simulatorPlayer, Alien alien) {
        BigNumber amount = simulatorPlayer.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT);
        double doubleChance = simulatorPlayer.getStatValue(AlienStat.DOUBLE_CHANCE).toDouble();
        double clamped = Math.clamp(doubleChance, 0, 1);
        // Mirrors AlienService.giveOfflineIncome expected value;
        // live lottery lessThan(roll) has the same 2-p expectation
        // (inversion quirk documented in spec, out of scope).
        return amount.copy().multiply(2 - clamped);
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

}
