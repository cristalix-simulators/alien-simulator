package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.shop.ShopProduct;

public class EggShopHandler implements ShopHandler {

    public EggShopHandler() {
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer, ShopProduct product) {
        if (!(product.getGameObject() instanceof GameEgg egg)) return false;
        simulatorPlayer.addItem(egg);
        return true;
    }

}
