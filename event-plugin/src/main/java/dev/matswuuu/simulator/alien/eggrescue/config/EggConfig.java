package dev.matswuuu.simulator.alien.eggrescue.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class EggConfig {

    @NotEmpty
    private Set<EggDefinition> eggs;

}
