package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.resource.ResourceElement;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

@Getter
public class ShopProductElement extends Button {

    private final ShopProduct product;

    public ShopProductElement(ShopProduct product) {
        this.product = product;
        GameObject gameObject = product.getGameObject();

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(64, 64))
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.TOP)
                .apply(gameObject);
        Text nameText = new Text(gameObject.getDisplayName())
                .setAutoSkip(176)
                .setPos(new V3(0, 14 + 64 + 14))
                .setOriginAndAlign(Relative.TOP);
        HorizontalLayout priceLayout = new HorizontalLayout()
                .setSpacing(8)
                .setPos(new V3(0, -14))
                .setOriginAndAlign(Relative.BOTTOM);
        for (GameResource resource : product.getResourcePrice()) {
            priceLayout.addChild(new ResourceElement(resource, false));
        }

        setButtonColor(ButtonColor.GRAY_62);
        setSize(new V3(200, 192));
        addChild(display, nameText, priceLayout);
    }

}
