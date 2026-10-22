package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.shop.handler.ShopHandler;

public class OrePickaxeHandler implements ShopHandler<AlienSimulatorPlayer> {

    private final OreService oreService;
    private final GameObjectService gameObjectService;

    public OrePickaxeHandler(OreService oreService,
                             GameObjectService gameObjectService) {
        this.oreService = oreService;
        this.gameObjectService = gameObjectService;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            ShopProduct product) {
        return product.getGameObject() instanceof OrePickaxe;
    }

    @Override
    public PurchaseStatus canPurchase(AlienSimulatorPlayer simulatorPlayer,
                                      ShopProduct product,
                                      BigNumber amount) {
        if (simulatorPlayer.getPickaxe() != null) {
            return PurchaseStatus.denied(SimulatorI18n.of(AlienI18n.SHOP_ALREADY_HAVE_PICKAXE));
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer,
                                   ShopProduct product,
                                   BigNumber amount) {
        OrePickaxe pickaxe = product.getGameObject();
        OrePickaxe playerPickaxe = gameObjectService.create(pickaxe.getName());
        simulatorPlayer.setPickaxe(playerPickaxe);

        if (oreService.isInMiningZone(simulatorPlayer)) {
            oreService.givePickaxe(simulatorPlayer);
        }

        return true;
    }

}
