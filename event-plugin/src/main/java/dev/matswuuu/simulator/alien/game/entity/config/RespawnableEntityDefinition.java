package dev.matswuuu.simulator.alien.game.entity.config;

import dev.matswuuu.simulator.alien.game.entity.mobs.AlienMobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
    /**
     * Which NMS mob class this definition spawns. The {@code type} inherited from
     * {@link EntityDefinition} stays required for the other events but is unused here, because the
     * mob is constructed directly rather than spawned as a vanilla entity.
     */
    @NotNull
    private AlienMobType mob = AlienMobType.BRUISER;

}
