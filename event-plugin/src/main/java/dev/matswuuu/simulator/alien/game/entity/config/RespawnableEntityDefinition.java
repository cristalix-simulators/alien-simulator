package dev.matswuuu.simulator.alien.game.entity.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Duration;

@EqualsAndHashCode(callSuper = true)
@Data
public class RespawnableEntityDefinition extends EntityDefinition {

    @NotBlank
    private String id;
    private Duration respawnInterval = Duration.ofMillis(-1);
    private double probability = 1.0;
    @NotBlank
    private String spawnPoint = "r-entity";

}
