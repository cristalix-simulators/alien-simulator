package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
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
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer,
                                   ShopProduct product,
                                   BigNumber amount) {
        if (!(product.getGameObject() instanceof AlienEgg egg)) return false;

        AlienEgg playerEgg = gameObjectService.create(egg.getName(), simulatorPlayer);
        return playerService.addItem(simulatorPlayer, playerEgg);
    }

}
