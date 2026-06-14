package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.TextureDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GameEggDefinition implements GameObjectDefinition<GameEgg> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private ModelDisplay modelDisplay;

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
        return description;
    }

    @Override
    public boolean supports(GameObject object) {
        if (object.getClass() != GameEgg.class) {
            return false;
        }

        GameEgg gameEgg = (GameEgg) object;
        return GameObjectDefinition.super.supports(gameEgg);
    }

}
