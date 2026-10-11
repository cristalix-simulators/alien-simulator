package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.mine.donate.MineralDoublerDonateProcessor;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.experimental.UtilityClass;

import java.util.concurrent.ThreadLocalRandom;

@UtilityClass
public class OreCalculator {

    public BigNumber oreCount(AlienSimulatorPlayer simulatorPlayer,
                              BigNumber baseQuantity,
                              ConfigSupplier<OreConfig> oreConfig) {
        BigNumber mineralAmount = simulatorPlayer.getStatValue(AlienStat.MINERAL_AMOUNT);
        BigNumber bonus = baseQuantity.copy().multiply(mineralAmount);

        double chance = oreConfig.get().getMineralDoublerChance();
        double doublerMultiplier = simulatorPlayer.hasPerk(MineralDoublerDonateProcessor.DONATE_ID)
                && ThreadLocalRandom.current().nextDouble() < chance ? 2 : 1;

        return baseQuantity.copy().add(bonus).multiply(doublerMultiplier);
    }

}
