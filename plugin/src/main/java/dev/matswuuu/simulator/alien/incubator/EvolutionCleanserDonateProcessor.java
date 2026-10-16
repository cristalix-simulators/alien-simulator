package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.ItemDonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;

public class EvolutionCleanserDonateProcessor extends ItemDonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = EvolutionCleanser.TYPE;

    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;

    public EvolutionCleanserDonateProcessor(GameObjectService gameObjectService,
                                           AlienSimulatorPlayerService playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    protected String getItemType() {
        return EvolutionCleanser.TYPE;
    }

    @Override
    protected long getCount() {
        return 1;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(DONATE_ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        EvolutionCleanser evolutionCleanser = gameObjectService.create(EvolutionCleanser.TYPE);
        evolutionCleanser.setQuantity(new BigNumber(getTotalCount(purchaseData)));
        playerService.addItem(simulatorPlayer, evolutionCleanser);
    }

}
