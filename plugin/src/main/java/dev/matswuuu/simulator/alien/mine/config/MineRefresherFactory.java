package dev.matswuuu.simulator.alien.mine.config;

import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;

public class MineRefresherFactory implements GameObjectFactory<MineRefresherDefinition, MineRefresher> {

    @Override
    public Class<?> getDefinitionType() {
        return MineRefresherDefinition.class;
    }

    @Override
    public MineRefresher create(MineRefresherDefinition definition) {
        MineRefresher mineRefresher = new MineRefresher();
        mineRefresher.setName(definition.getName());
        mineRefresher.setQuantity(new BigNumber(1));
        normalize(definition, mineRefresher);
        return mineRefresher;
    }

    @Override
    public void normalize(MineRefresherDefinition definition, MineRefresher mineRefresher) {
        if (definition.supports(mineRefresher)) {
            mineRefresher.setDisplayName(definition.getDisplayName());
            mineRefresher.setDescription(definition.getDescription());
            mineRefresher.setDisplay(definition.getTextureDisplay());
        }
    }

}