package dev.matswuuu.simulator.alien.mine.config.rawitem;

import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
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
    @NonNull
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

}
