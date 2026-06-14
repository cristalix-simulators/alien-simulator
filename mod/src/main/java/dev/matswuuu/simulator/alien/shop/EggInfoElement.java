package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.game.GameObject;
import gg.cristalix.enginex.element.Text;

public class EggInfoElement extends ShopInfoElement {

    private final Text descriptionText;

    public EggInfoElement(ShopDefinition shopDefinition) {
        super(shopDefinition);
        this.descriptionText = new Text();
        addChild(descriptionText);
    }

    @Override
    public void select(ShopProduct product) {
        super.select(product);
        GameObject gameObject = product.getGameObject();
        descriptionText.setValue(gameObject.getDescription());
    }

}
