package dev.matswuuu.simulator.alien.mine.config.ufo;

import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;

@Data
public class UfoDefinition implements GameObjectDefinition<Ufo> {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotNull
    private EntityModelDisplay modelDisplay;
    @Min(1)
    private int bagCapacity;
    @NotNull
    private Duration miningSpeed;
    @Min(0)
    private double movementSpeed;
    @Min(0)
    private float width = 0.6F;
    @Min(0)
    private float height = 1.9F;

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

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }

}
