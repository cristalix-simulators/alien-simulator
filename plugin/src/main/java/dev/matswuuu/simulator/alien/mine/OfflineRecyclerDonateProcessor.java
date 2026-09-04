package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;

public class OfflineRecyclerDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "offline-recycler";

    private final PerkService perkService;

    public OfflineRecyclerDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean process(AlienSimulatorPlayer simulatorPlayer,
                           PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void postProcess(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        perkService.initializePerks(simulatorPlayer);
    }
}
