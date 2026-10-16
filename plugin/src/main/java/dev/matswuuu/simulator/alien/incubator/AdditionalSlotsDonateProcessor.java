package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;

public class AdditionalSlotsDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "additional-slots";

    private final PerkService perkService;
    private final IncubatorService incubatorService;

    public AdditionalSlotsDonateProcessor(PerkService perkService,
                                          IncubatorService incubatorService) {
        this.perkService = perkService;
        this.incubatorService = incubatorService;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        perkService.initializePerks(simulatorPlayer);
        incubatorService.normalizeSlots(simulatorPlayer);
    }

}
