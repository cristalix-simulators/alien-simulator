package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.shop.payload.BuyShopProductPayload;
import dev.matswuuu.simulator.game.resource.GameResource;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;

public abstract class ShopInfoElement extends Container {

    protected final Button buyButton;
    protected ShopProduct selectedProduct;

    public ShopInfoElement(Shop shop) {
        this.buyButton = new Button()
                .setSize(new V3(372, 38))
                .setOriginAndAlign(Relative.BOTTOM);
        buyButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            buyButton.setActiveInstant(false);
            BuyShopProductPayload payload = new BuyShopProductPayload(
                    shop.getId(),
                    selectedProduct.getGameObject().getName()
            );
            MessageService.get().sendJson(AlienChannel.BUY_SHOP_PRODUCT, payload);
        });

        setSize(new V3(372, 578));
        addChild(buyButton);
    }

    public void select(ShopProduct product) {
        this.selectedProduct = product;
    }

    public ShopProductState getState(Collection<GameResource> playerResources,
                                     ShopProduct product) {
        return product.canBuy(playerResources) ?
                ShopProductState.CAN_BUY : ShopProductState.NOT_ENOUGH_RESOURCES;
    }

    public void updateState(Collection<GameResource> playerResources, ShopProduct product) {
        ShopProductState state = getState(playerResources, product);
        buyButton.setButtonColorInstant(state.getButtonColor());
        buyButton.setText(state.getText());
        buyButton.setActiveInstant(state.isActive());
    }

}
