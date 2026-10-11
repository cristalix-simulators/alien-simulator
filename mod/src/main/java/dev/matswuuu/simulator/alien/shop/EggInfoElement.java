package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.AlienEvolutionLayout;
import dev.matswuuu.simulator.element.StatsLayout;
import dev.matswuuu.simulator.shop.ShopInfoElement;
import dev.matswuuu.simulator.shop.ShopProduct;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

public class EggInfoElement extends ShopInfoElement {

    private final StatsLayout statsLayout;
    private final AlienEvolutionLayout evolutionLayout;

    public EggInfoElement() {
        double maxWidth = getSizeX();

        this.statsLayout = new StatsLayout();
        statsLayout.setMaxWidth(maxWidth);

        this.evolutionLayout = new AlienEvolutionLayout(maxWidth);

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(14)
                .addChild(statsLayout, evolutionLayout);

        addChild(layout);
    }

    @Override
    public void select(ShopProduct product) {
        super.select(product);
        AlienEgg alienEgg = product.getGameObject();
        statsLayout.setStats(alienEgg.getAlien().getStats());
        evolutionLayout.setEvolutionDefinitions(alienEgg.getEvolutions(), alienEgg.getEvolutionRange());
    }

}
