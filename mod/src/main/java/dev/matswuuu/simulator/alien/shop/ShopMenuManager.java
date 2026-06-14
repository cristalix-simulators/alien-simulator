package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.shop.payload.OpenShopMenuPayload;
import gg.cristalix.enginex.Enginex;

public class ShopMenuManager implements Bean {

    @Override
    public void init() {
        MessageService.registerListener(
                OpenShopMenuPayload.class, AlienChannel.OPEN_SHOP_MENU,
                payload -> {
                    ShopMenu menu = new ShopMenu(payload.getShopDefinition());
                    menu.updateBalance(payload.getPlayerResources());
                    menu.open();
                }
        );
    }

}
