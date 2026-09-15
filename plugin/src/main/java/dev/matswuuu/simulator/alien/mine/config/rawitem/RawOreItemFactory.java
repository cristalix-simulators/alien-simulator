package dev.matswuuu.simulator.alien.mine.config.rawitem;

import dev.matswuuu.simulator.alien.mine.config.ufo.UfoDefinition;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class RawOreItemFactory implements GameObjectFactory<RawOreItemDefinition, RawOreItem> {

    @Override
    public Class<?> getDefinitionType() {
        return RawOreItemDefinition.class;
    }

    @Override
    public RawOreItem create(RawOreItemDefinition definition) {
        RawOreItem oreItem = new RawOreItem();
        oreItem.setName(definition.getName());
        oreItem.setQuantity(new BigNumber());
        normalize(definition, oreItem);
        return oreItem;
    }

    @Override
    public void normalize(RawOreItemDefinition definition, RawOreItem oreItem) {
        if (definition.supports(oreItem)) {
            oreItem.setDisplayName(definition.getDisplayName());
            oreItem.setDescription(definition.getDescription());
            oreItem.setModelDisplay(definition.getModelDisplay());
        }
    }

}
