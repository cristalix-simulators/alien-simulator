package dev.matswuuu.simulator.alien.mine.donate;

import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;

public class MineRefresherDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = "ore-refresh-charge";

    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;

    public MineRefresherDonateProcessor(GameObjectService gameObjectService,
                                        AlienSimulatorPlayerService playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        MineRefresher mineRefresher = gameObjectService.create(MineRefresher.TYPE);
        mineRefresher.setQuantity(new BigNumber(purchaseData.count()));
        playerService.addItem(simulatorPlayer, mineRefresher);
    }

}