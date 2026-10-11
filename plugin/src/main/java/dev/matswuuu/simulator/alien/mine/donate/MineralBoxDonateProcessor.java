package dev.matswuuu.simulator.alien.mine.donate;

import dev.matswuuu.simulator.alien.mine.config.rawitem.RawOreItemDefinition;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.util.RandomUtils;

public class MineralBoxDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, Void> {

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

    private int getTotalCount(PurchaseData<Void> purchaseData) {
        return MINERALS_COUNT * purchaseData.count();
    }

    @Override
    public PurchaseStatus canPurchase(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        int limit = playerInventory.getLimit(RawOreItem.TYPE);
        long existing = playerInventory.countItem(RawOreItem.TYPE);
        int total = getTotalCount(purchaseData);
        return total + existing >= limit
                ? PurchaseStatus.denied("Недостаточно места в инвентаре")
                : PurchaseStatus.allowed();
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return purchaseData.id().equals(ID);
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        var oreDefinitions = gameObjectService.getAllDefinitions(RawOreItemDefinition.class);
        int totalCount = getTotalCount(purchaseData);
        int perType = totalCount / oreDefinitions.size();

        for (RawOreItemDefinition oreDefinition : oreDefinitions) {
            RawOreItem ore = gameObjectService.create(oreDefinition);
            ore.setQuantity(new BigNumber(perType));
            playerService.addItem(simulatorPlayer, ore);
        }
    }

}
