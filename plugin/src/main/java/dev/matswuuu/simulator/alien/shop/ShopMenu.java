package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.shop.payload.OpenShopMenuPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public class ShopMenu {

    private final MessageService messageService;
    private final ShopService shopService;

    public ShopMenu(MessageService messageService,
                    ShopService shopService) {
        this.messageService = messageService;
        this.shopService = shopService;
    }

    public void open(SimulatorPlayer simulatorPlayer, String shopId) {
        ShopDefinition shopDefinition = shopService.getShopDefinition(shopId)
                        .orElseThrow(() -> new IllegalStateException("Shop definition not found"));
        open(simulatorPlayer, shopDefinition);
    }

    public void open(SimulatorPlayer simulatorPlayer, ShopDefinition shopDefinition) {
        var payload = new OpenShopMenuPayload(
                shopDefinition,
                simulatorPlayer.getResources().values()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_SHOP_MENU, payload);
    }

}
