package dev.matswuuu.simulator.alien.mine.config.pickaxe;

import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.game.GameObjectFactory;

public class OrePickaxeFactory implements GameObjectFactory<OrePickaxeDefinition, OrePickaxe> {

    @Override
    public Class<?> getDefinitionType() {
        return OrePickaxeDefinition.class;
    }

    @Override
    public OrePickaxe create(OrePickaxeDefinition definition) {
        OrePickaxe pickaxe = new OrePickaxe();
        pickaxe.setName(definition.getName());
        normalize(definition, pickaxe);
        return pickaxe;
    }

    @Override
    public void normalize(OrePickaxeDefinition definition, OrePickaxe pickaxe) {
        if (definition.supports(pickaxe)) {
            pickaxe.setDisplayName(definition.getDisplayName());
            pickaxe.setDescription(definition.getDescription());
            pickaxe.setDisplay(definition.getItemDisplay());
            pickaxe.setRadius(definition.getRadius());
        }
    }

}
