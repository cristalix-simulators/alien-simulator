package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;

public class EvolutionSelectorDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = EvolutionSelector.TYPE;

    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;

    public EvolutionSelectorDonateProcessor(GameObjectService gameObjectService,
                                            AlienSimulatorPlayerService playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    public boolean process(AlienSimulatorPlayer simulatorPlayer,
                           PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void postProcess(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        playerService.addItem(simulatorPlayer, gameObjectService.create(EvolutionSelector.TYPE));
    }

}