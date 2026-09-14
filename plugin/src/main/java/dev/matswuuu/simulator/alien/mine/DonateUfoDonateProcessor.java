package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.mine.ufo.UfoService;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;

public class DonateUfoDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    private static final String DONATE_UFO_ID = "ufo";
    private final GameObjectService gameObjectService;
    private final UfoService ufoService;

    public DonateUfoDonateProcessor(GameObjectService gameObjectService,
                                    UfoService ufoService) {
        this.gameObjectService = gameObjectService;
        this.ufoService = ufoService;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_UFO_ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        ServerUfo ufo = gameObjectService.create(DONATE_UFO_ID);
        simulatorPlayer.setUfo(ufo);
        if (ufoService.isInMiningWorld(simulatorPlayer)) {
            ufoService.spawnUfo(simulatorPlayer);
        }
    }

}
