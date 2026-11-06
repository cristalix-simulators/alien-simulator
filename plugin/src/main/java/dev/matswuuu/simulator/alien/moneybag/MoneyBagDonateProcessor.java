package dev.matswuuu.simulator.alien.moneybag;

import dev.matswuuu.simulator.alien.alien.AlienCalculator;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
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
        return AlienCalculator.expectedMoneyPerSecond(simulatorPlayer)
                .multiply(60)
                .multiply(minutes)
                .add(100);
    }

    @Override
    public PurchaseStatus canPurchase(AlienSimulatorPlayer simulatorPlayer,
                                      PurchaseData<Void> purchaseData) {
        BigNumber money = calculate(simulatorPlayer, purchaseData.id()).multiply(purchaseData.count());
        return money.lessThan(1)
                ? PurchaseStatus.denied(SimulatorI18n.COMMON_UNEXPECTED_ERROR)
                : PurchaseStatus.allowed();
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
