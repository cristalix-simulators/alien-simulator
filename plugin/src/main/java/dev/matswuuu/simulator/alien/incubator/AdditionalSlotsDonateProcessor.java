package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;

public class AdditionalSlotsDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "additional-slots";

    private final IncubatorService incubatorService;

    public AdditionalSlotsDonateProcessor(IncubatorService incubatorService) {
        this.incubatorService = incubatorService;
    }

    @Override
    public boolean process(AlienSimulatorPlayer simulatorPlayer,
                           PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void postProcess(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        incubatorService.normalizeSlots(simulatorPlayer);
    }

}
