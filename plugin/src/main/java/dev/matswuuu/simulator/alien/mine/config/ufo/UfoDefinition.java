package dev.matswuuu.simulator.alien.mine.config.ufo;

import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import lombok.Data;

@Data
public class UfoDefinition implements GameObjectDefinition<Ufo> {

    private String name;
    private String displayName;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return "";
    }

}
