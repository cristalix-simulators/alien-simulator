package dev.matswuuu.simulator.alien.moneybag;

import dev.matswuuu.simulator.alien.alien.stats.ProductionStatsCalculator;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.number.BigNumber;

import java.util.Map;

public class MoneyBagDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    // TODO: Move to config
    public static final Map<String, Integer> IDS = Map.of(
            "money-bag-small", 10,
            "money-bag-medium", 30,
            "money-bag-large", 90
    );

    public static BigNumber calculate(AlienSimulatorPlayer simulatorPlayer, String id) {
        int minutes = IDS.get(id);
        return ProductionStatsCalculator.expectedPerSecond(simulatorPlayer)
                .multiply(60)
                .multiply(minutes);
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return IDS.containsKey(purchaseData.id());
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        BigNumber value = calculate(simulatorPlayer, purchaseData.id()).multiply(purchaseData.count());
        simulatorPlayer.addResource("money", value);
    }

}
