package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;

public class OfflineRecyclerDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "offline-recycler";

    @Override
    public boolean process(AlienSimulatorPlayer simulatorPlayer,
                           PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

}
