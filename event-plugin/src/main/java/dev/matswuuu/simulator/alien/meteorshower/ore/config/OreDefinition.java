package dev.matswuuu.simulator.alien.meteorshower.ore.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.bukkit.Material;

import java.time.Duration;
import java.util.Set;

@Data
public class OreDefinition {

    @NotBlank
    private String id;
    @NotEmpty
    private Set<Material> materials;
    private Duration respawnInterval = Duration.ofMillis(-1);
    @Positive
    private int points;

}
