package dev.matswuuu.simulator.alien.starexpedition.tower.config;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.bukkit.entity.EntityType;

import java.time.Duration;

/**
 * The tower the aliens march on.
 *
 * <p>Binds from {@code simulator.event.starExpedition.tower}. A percentage is used for
 * {@code lostPointsPercent} rather than the fraction convention of {@code HydraConfig}, so that
 * the configured number reads the same way the in-game message states the rule.
 */
@Data
public class TowerConfig {

    @NotBlank
    private String displayName;
    @NotBlank
    private String spawnPoint = "tower";
    @NotNull
    private EntityType entityType = EntityType.MAGMA_CUBE;
    @Positive
    private int hitboxSize = 4;
    @Positive
    private double maxHealth = 1000.0D;
    @NotNull
    private EntityModelDisplay modelDisplay;
    @NotNull
    private Duration spawnDuration;
    @NotNull
    private Duration invulnerableDuration;
    @Min(0)
    @Max(100)
    private int lostPointsPercent = 50;

}
