package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.shop.payload.OpenShopMenuPayload;
import gg.cristalix.enginex.Enginex;

public class ShopMenuManager implements Bean {

    private ShopMenu menu;

    @Override
    public void init() {
        this.menu = new ShopMenu();
        menu.registerInfoElement(AlienEgg.TYPE, new EggInfoElement());
        menu.registerInfoElement(OrePickaxe.TYPE, new OrePickaxeInfoElement());

        MessageService.registerListener(
                OpenShopMenuPayload.class, AlienChannel.OPEN_SHOP_MENU,
                payload -> {
                    String selectedProduct = null;
                    double scrollProgress = 0;
                    if (Enginex.getCurrentScreen() instanceof ShopMenu
                            && payload.getShop().getId().equals(menu.getShop().getId())) {
                        selectedProduct = menu.getSelectedElement().getProduct().getGameObject().getName();
                        scrollProgress = menu.getProductScroll().getScrollProgress();
                    }

                    menu.setShop(payload.getShop());
                    menu.updateBalance(payload.getPlayerResources());
                    menu.open();

                    if (selectedProduct != null) {
                        menu.setSelected(selectedProduct);
                        menu.getProductScroll().setScrollProgress(scrollProgress);
                    }
                }
        );
    }

}
