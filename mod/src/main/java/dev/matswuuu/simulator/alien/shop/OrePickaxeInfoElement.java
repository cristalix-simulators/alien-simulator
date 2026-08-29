package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.AlienEvolutionLayout;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.element.StatsLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

public class OrePickaxeInfoElement extends ShopInfoElement {

    private final StatsLayout statsLayout;

    public OrePickaxeInfoElement() {
        double maxWidth = getSizeX();

        this.statsLayout = new StatsLayout();
        statsLayout.setMaxWidth(maxWidth);

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(14)
                .addChild(statsLayout);

        addChild(layout);
    }

    @Override
    public void select(ShopProduct product) {
        super.select(product);
        OrePickaxe orePickaxe = product.getGameObject();
    }

}
