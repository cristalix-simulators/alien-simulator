package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;

public class DonatePickaxeDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    private static final String DONATE_PICKAXE_ID = "donate-pickaxe";
    private final GameObjectService gameObjectService;
    private final OreService oreService;

    public DonatePickaxeDonateProcessor(GameObjectService gameObjectService,
                                        OreService oreService) {
        this.gameObjectService = gameObjectService;
        this.oreService = oreService;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_PICKAXE_ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        OrePickaxe pickaxe = gameObjectService.create(DONATE_PICKAXE_ID);
        simulatorPlayer.setPickaxe(pickaxe);
        if (oreService.isInMiningZone(simulatorPlayer)) {
            oreService.givePickaxe(simulatorPlayer);
        }
    }

}
