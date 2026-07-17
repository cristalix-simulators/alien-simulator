package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.game.PlayerService;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.shop.ShopProduct;

public class OrePickaxeHandler implements ShopHandler {

    private final OreService oreService;

    public OrePickaxeHandler(OreService oreService) {
        this.oreService = oreService;
    }

    @Override
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer, ShopProduct product) {
        if (!(product.getGameObject() instanceof OrePickaxe pickaxe)) return false;
        if (simulatorPlayer.getPickaxe() != null) return false;
        simulatorPlayer.setPickaxe(pickaxe);
        if (oreService.isInMiningZone(simulatorPlayer)) {
            oreService.givePickaxe(simulatorPlayer);
        }
        return true;
    }

}
