package dev.matswuuu.simulator.alien.mine.donate;

import dev.matswuuu.simulator.alien.mine.config.rawitem.RawOreItemDefinition;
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
import dev.matswuuu.simulator.util.RandomUtils;

public class MineralBoxDonateProcessor extends ItemDonateProcessor<AlienSimulatorPlayer, Void> {

    private static final String ID = "mineral-box";
    // TODO: Move to config
    private static final int MINERALS_COUNT = 100;

    private final GameObjectService gameObjectService;
    private final AlienSimulatorPlayerService playerService;

    public MineralBoxDonateProcessor(GameObjectService gameObjectService,
                                     AlienSimulatorPlayerService playerService) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
    }

    @Override
    protected String getItemType() {
        return RawOreItem.TYPE;
    }

    @Override
    protected long getCount() {
        return MINERALS_COUNT;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        var oreDefinitions = gameObjectService.getAllDefinitions(RawOreItemDefinition.class);
        long totalCount = getTotalCount(purchaseData);
        long perType = totalCount / oreDefinitions.size();

        for (RawOreItemDefinition oreDefinition : oreDefinitions) {
            RawOreItem ore = gameObjectService.create(oreDefinition);
            ore.setQuantity(new BigNumber(perType));
            playerService.addItem(simulatorPlayer, ore);
        }
    }

}
