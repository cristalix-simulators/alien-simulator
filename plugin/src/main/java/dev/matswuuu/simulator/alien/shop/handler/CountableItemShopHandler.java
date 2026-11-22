package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.shop.handler.ShopHandler;

import java.util.Set;

/**
 * Sells countable items of the given types by adding a stack of the bought quantity to the
 * inventory. Shop handlers are matched in no particular order, so the types must not be sold by
 * another handler.
 */
public class CountableItemShopHandler implements ShopHandler<AlienSimulatorPlayer> {

    private final AlienSimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;
    private final Set<Class<? extends CountableItem>> itemTypes;

    public CountableItemShopHandler(AlienSimulatorPlayerService playerService,
                                    GameObjectService gameObjectService,
                                    Set<Class<? extends CountableItem>> itemTypes) {
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
        this.itemTypes = itemTypes;
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            ShopProduct product) {
        GameObject gameObject = product.getGameObject();
        return itemTypes.stream().anyMatch(type -> type.isInstance(gameObject));
    }

    @Override
    public PurchaseStatus canPurchase(AlienSimulatorPlayer simulatorPlayer,
                                      ShopProduct product,
                                      BigNumber amount) {
        GameObject item = product.getGameObject();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        // Resources are credited past the inventory, so only stored items are capped by its limits
        if (item instanceof GameResource || inventory.isUnlimited(item)) {
            return PurchaseStatus.allowed();
        }

        long freeSpace = inventory.getLimit(item) - inventory.countItem(item);
        if (totalQuantity(product, amount).greaterThan(freeSpace)) {
            return PurchaseStatus.denied(SimulatorI18n.of(AlienI18n.SHOP_NO_SPACE));
        }

        return PurchaseStatus.allowed();
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer,
                                   ShopProduct product,
                                   BigNumber amount) {
        GameObject item = gameObjectService.create(product.getGameObject().getName());
        ((CountableItem) item).setQuantity(totalQuantity(product, amount));
        return playerService.addItem(simulatorPlayer, item);
    }

    private BigNumber totalQuantity(ShopProduct product, BigNumber amount) {
        return product.getQuantity().multiply(amount);
    }

}
