package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.shop.handler.ShopHandler;

public class EggShopHandler implements ShopHandler<AlienSimulatorPlayer> {

    private final AlienSimulatorPlayerService playerService;

    public EggShopHandler(AlienSimulatorPlayerService playerService) {
        this.playerService = playerService;
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer, ShopProduct product) {
        if (!(product.getGameObject() instanceof AlienEgg egg)) return false;
        return playerService.addItem(simulatorPlayer, egg);
    }

}
