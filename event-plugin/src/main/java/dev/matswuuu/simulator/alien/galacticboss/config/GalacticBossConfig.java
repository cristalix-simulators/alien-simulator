package dev.matswuuu.simulator.alien.galacticboss.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GalacticBossConfig {

    @NotBlank
    private String gunId;

}
