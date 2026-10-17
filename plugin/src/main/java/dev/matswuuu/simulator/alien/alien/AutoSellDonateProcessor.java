package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.confimation.data.Confirmation;

public class AutoSellDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "auto-sell";

    private final PerkService perkService;

    public AutoSellDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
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

        Confirmation confirmation = Confirmation.builder()
                .backgroundColor(Palette.GRAY_DARK_62)
                .build();
    }

}
