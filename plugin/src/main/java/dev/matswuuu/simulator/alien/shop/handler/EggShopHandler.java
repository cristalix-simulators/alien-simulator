package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.alien.shop.ShopProduct;

public class EggShopHandler implements ShopHandler {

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
