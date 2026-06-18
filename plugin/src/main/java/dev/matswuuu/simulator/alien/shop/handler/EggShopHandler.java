package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.game.PlayerService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.shop.ShopProduct;

public class EggShopHandler implements ShopHandler {

    private final PlayerService playerService;

    public EggShopHandler(PlayerService playerService) {
        this.playerService = playerService;
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer, ShopProduct product) {
        if (!(product.getGameObject() instanceof GameEgg egg)) return false;
        return playerService.addItem(simulatorPlayer, egg);
    }

}
