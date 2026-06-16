package dev.matswuuu.simulator.alien.incubator.config;

import dev.matswuuu.simulator.visual.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class IncubatorSlotDefinition {

    public static final String SPAWN_POINT = "incubator";

    @NotBlank
    private String id;
    @NotNull
    private ModelDisplay modelDisplay;

}
