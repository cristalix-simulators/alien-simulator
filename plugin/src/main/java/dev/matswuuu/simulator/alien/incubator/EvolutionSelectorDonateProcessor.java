package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;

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
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        EvolutionSelector evolutionSelector = gameObjectService.create(EvolutionSelector.TYPE);
        evolutionSelector.setQuantity(new BigNumber(purchaseData.count()));
        playerService.addItem(simulatorPlayer, evolutionSelector);
    }

}