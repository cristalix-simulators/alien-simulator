package dev.matswuuu.simulator.alien.eggrescue.egg.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class EggConfig {

    @NotBlank
    private String eggPoint = "egg";
    @NotEmpty
    private Set<EggDefinition> eggs;

}
