package dev.matswuuu.simulator.alien.shop.handler;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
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
    public boolean proceedPurchase(AlienSimulatorPlayer simulatorPlayer,
                                   ShopProduct product,
                                   BigNumber amount) {
        if (!(product.getGameObject() instanceof OrePickaxe pickaxe)) return false;
        if (simulatorPlayer.getPickaxe() != null) return true;

        OrePickaxe playerPickaxe = gameObjectService.create(pickaxe.getName());
        simulatorPlayer.setPickaxe(playerPickaxe);

        if (oreService.isInMiningZone(simulatorPlayer)) {
            oreService.givePickaxe(simulatorPlayer);
        }

        return true;
    }

}
