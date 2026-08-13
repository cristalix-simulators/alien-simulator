package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.resource.ResourceElement;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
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
                .setSize(new V3(96, 96))
                .setPos(new V3(28, 0))
                .setOriginAndAlign(Relative.LEFT)
                .apply(gameObject);

        Text nameText = new Text(gameObject.getDisplayName())
                .setScale(1.24)
                .setFont(Font.MINECRAFT_FIVE);
        Text descriptionText = new Text(gameObject.getDescription())
                .setColor(MinecraftColor.MINECRAFT_7);
        VerticalLayout textLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(display.getPosX() + display.getSizeX() + 14, 28))
                .addChild(nameText, descriptionText);

        HorizontalLayout priceLayout = new HorizontalLayout()
                .setSpacing(8)
                .setPos(new V3(-14, 14))
                .setOriginAndAlign(Relative.RIGHT);
        for (GameResource resource : product.getResourcePrice()) {
            priceLayout.addChild(new ResourceElement(resource, false));
        }

        setButtonColor(ButtonColor.GRAY_62);
        setSize(new V3(826 - 14, 128));
        addChild(display, textLayout, priceLayout);
    }

}
