package dev.matswuuu.simulator.alien.meteorshower.ore.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class OreConfig {

    @NotBlank
    private String orePoint = "ore";
    @NotBlank
    private String defaultPickaxe;
    @NotEmpty
    private Set<OreDefinition> ores;

}
