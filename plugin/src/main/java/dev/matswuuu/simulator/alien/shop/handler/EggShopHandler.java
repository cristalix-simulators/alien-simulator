package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.shop.handler.ShopHandler;

public class EggShopHandler implements ShopHandler<AlienSimulatorPlayer> {

    private final AlienSimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;

    public EggShopHandler(AlienSimulatorPlayerService playerService,
                          GameObjectService gameObjectService) {
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            ShopProduct product) {
        return product.getGameObject() instanceof AlienEgg;
    }

    @Override
    public PurchaseStatus canPurchase(AlienSimulatorPlayer simulatorPlayer,
                                      ShopProduct product,
                                      BigNumber amount) {
        AlienEgg egg = product.getGameObject();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        if (inventory.getUnlimitedItems().contains(egg.getName())) {
            return PurchaseStatus.allowed();
        }

        long freeSpace = inventory.getLimit(egg) - inventory.countItem(egg);
        if (totalQuantity(product, amount) > freeSpace) {
            return PurchaseStatus.denied(SimulatorI18n.of(AlienI18n.SHOP_NO_SPACE));
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer,
                                   ShopProduct product,
                                   BigNumber amount) {
        AlienEgg egg = product.getGameObject();
        int quantity = (int) totalQuantity(product, amount);
        for (int i = 0; i < quantity; i++) {
            AlienEgg playerEgg = gameObjectService.create(egg.getName(), simulatorPlayer);
            if (!playerService.addItem(simulatorPlayer, playerEgg)) {
                return false;
            }
        }

        return true;
    }

    private long totalQuantity(ShopProduct product, BigNumber amount) {
        return product.getQuantity().multiply(amount).toLong();
    }

}
