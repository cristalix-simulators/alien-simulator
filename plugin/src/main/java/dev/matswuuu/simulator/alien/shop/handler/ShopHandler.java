package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.shop.ShopProduct;

public interface ShopHandler {

    boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer, ShopProduct product);

}
