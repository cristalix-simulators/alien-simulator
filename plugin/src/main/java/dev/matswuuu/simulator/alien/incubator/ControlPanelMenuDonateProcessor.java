package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;

public class ControlPanelMenuDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "control-panel-menu";

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

}
