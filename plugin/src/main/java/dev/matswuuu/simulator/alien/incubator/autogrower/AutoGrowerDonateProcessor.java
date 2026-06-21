package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;

public class AutoGrowerDonateProcessor implements DonateProcessor<AlienSimulatorPlayer> {

    @Override
    public boolean process(AlienSimulatorPlayer simulatorPlayer, PurchaseData purchaseData) {
        return purchaseData.id().equals(AutoGrower.DONATE_ID);
    }

}
