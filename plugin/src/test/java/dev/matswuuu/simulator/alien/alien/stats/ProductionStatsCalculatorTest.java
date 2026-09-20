package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import org.junit.jupiter.api.Test;

public class ProductionStatsCalculatorTest {

    private AlienSimulatorPlayer playerWith(double productionStat, double doubleChance, double baseProduction) {
        AlienSimulatorPlayer player = mock(AlienSimulatorPlayer.class);
        when(player.calculate(any(), eq(AlienStat.PRODUCTION_AMOUNT)))
                .thenAnswer(inv -> ((BigNumber) inv.getArgument(0)).copy().multiply(productionStat));
        when(player.getStatValue(AlienStat.DOUBLE_CHANCE)).thenReturn(new BigNumber(doubleChance));
        return player;
    }

    private Alien alienWith(double production) {
        Alien alien = mock(Alien.class);
        when(alien.getProductionAmount()).thenReturn(new BigNumber(production));
        return alien;
    }

    @Test
    public void noDoubleChanceMeansMultiplierOne() {
        BigNumber result = ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, 0.0, 100.0), alienWith(100.0));
        assertEquals(100.0, result.toDouble(), 1e-9);
    }

    @Test
    public void halfDoubleChanceMeansMultiplierOneAndHalf() {
        BigNumber result = ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, 0.5, 100.0), alienWith(100.0));
        assertEquals(150.0, result.toDouble(), 1e-9);
    }

    @Test
    public void productionStatMultipliesBeforeDoubleChance() {
        BigNumber result = ProductionStatsCalculator.expectedPerSecond(
                playerWith(2.0, 0.5, 100.0), alienWith(100.0));
        assertEquals(300.0, result.toDouble(), 1e-9);
    }

    @Test
    public void doubleChanceClampedToZeroOne() {
        assertEquals(200.0, ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, 5.0, 100.0), alienWith(100.0)).toDouble(), 1e-9);
        assertEquals(100.0, ProductionStatsCalculator.expectedPerSecond(
                playerWith(1.0, -3.0, 100.0), alienWith(100.0)).toDouble(), 1e-9);
    }

    @Test
    public void doesNotMutateAlienProductionAmount() {
        Alien alien = alienWith(100.0);
        ProductionStatsCalculator.expectedPerSecond(playerWith(3.0, 0.5, 100.0), alien);
        verify(alien, atLeastOnce()).getProductionAmount();
        assertEquals(100.0, alien.getProductionAmount().toDouble(), 1e-9);
    }
}
