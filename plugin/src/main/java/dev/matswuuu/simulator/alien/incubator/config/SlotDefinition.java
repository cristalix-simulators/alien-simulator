package dev.matswuuu.simulator.alien.incubator.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Set;

@Data
public class SlotDefinition {

    public static final String SPAWN_POINT = "incubator";

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private Set<String> allowedPlaceTypes;
    @NotNull
    private ModelDisplay modelDisplay;
    private boolean free;

}
