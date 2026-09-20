package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ProductionStatsCalculator {

    public BigNumber expectedPerSecond(AlienSimulatorPlayer player, Alien alien) {
        BigNumber amount = player.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT);
        double doubleChance = player.getStatValue(AlienStat.DOUBLE_CHANCE).toDouble();
        double clamped = Math.min(1.0, Math.max(0.0, doubleChance));
        // Mirrors AlienService.giveOfflineIncome expected value; live lottery lessThan(roll) has the same 2-p expectation (inversion quirk documented in spec, out of scope).
        return amount.copy().multiply(2.0 - clamped);
    }
}
