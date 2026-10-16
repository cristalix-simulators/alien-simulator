package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.ItemDonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;

public class EvolutionSelectorDonateProcessor extends ItemDonateProcessor<AlienSimulatorPlayer, Void> {

    public static final String DONATE_ID = EvolutionSelector.TYPE;

    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;

    public EvolutionSelectorDonateProcessor(GameObjectService gameObjectService,
                                            AlienSimulatorPlayerService playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    protected String getItemType() {
        return EvolutionSelector.TYPE;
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
        EvolutionSelector evolutionSelector = gameObjectService.create(EvolutionSelector.TYPE);
        evolutionSelector.setQuantity(new BigNumber(getTotalCount(purchaseData)));
        playerService.addItem(simulatorPlayer, evolutionSelector);
    }

}