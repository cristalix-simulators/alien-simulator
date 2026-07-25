package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.shop.payload.OpenShopMenuPayload;

public class ShopMenuManager implements Bean {

    private ShopMenu menu;

    @Override
    public void init() {
        this.menu = new ShopMenu();

        MessageService.registerListener(
                OpenShopMenuPayload.class, AlienChannel.OPEN_SHOP_MENU,
                payload -> {
                    menu.setShop(payload.getShop());
                    menu.updateBalance(payload.getPlayerResources());
                    menu.open();
                }
        );
    }

}
