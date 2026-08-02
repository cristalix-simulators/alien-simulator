package dev.matswuuu.simulator.alien.mine.config.rawitem;

import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NonNull;

@Data
public class RawOreItemDefinition implements GameObjectDefinition<RawOreItem> {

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
    public Display getDisplay() {
        return modelDisplay;
    }

}
