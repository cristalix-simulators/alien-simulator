package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;

public class OfflineIncomeDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "offline-income";

    private final PerkService perkService;

    public OfflineIncomeDonateProcessor(PerkService perkService) {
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
