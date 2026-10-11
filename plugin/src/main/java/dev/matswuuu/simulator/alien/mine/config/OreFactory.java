package dev.matswuuu.simulator.alien.mine.config;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.game.GameObjectFactory;

public class OreFactory implements GameObjectFactory<OreDefinition, Ore> {

    @Override
    public Class<?> getDefinitionType() {
        return OreDefinition.class;
    }

    @Override
    public Ore create(OreDefinition definition) {
        Ore ore = new Ore();
        ore.setName(definition.getName());
        normalize(definition, ore);
        return ore;
    }

    @Override
    public void normalize(OreDefinition definition, Ore ore) {
        if (definition.supports(ore)) {
            ore.setDisplayName(definition.getDisplayName());
            ore.setRespawnInterval(definition.getRespawnInterval());
            ore.setHardness(definition.getHardness());
            ore.setLoot(definition.getLoot());
        }
    }

}
