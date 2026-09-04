package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.perk.PerkService;
import org.bukkit.entity.Player;

public class JetpackDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "jetpack";

    private final PerkService perkService;

    public JetpackDonateProcessor(PerkService perkService) {
        this.perkService = perkService;
    }

    @Override
    public boolean process(AlienSimulatorPlayer simulatorPlayer,
                           PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void postProcess(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        Player player = simulatorPlayer.getPlayer();
        player.setAllowFlight(true);
        perkService.initializePerks(simulatorPlayer);
    }
}
