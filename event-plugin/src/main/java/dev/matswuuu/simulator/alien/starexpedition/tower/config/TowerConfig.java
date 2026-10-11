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
    @Positive
    private float width = 4;
    @Positive
    private float height = 4;
    @Positive
    private float maxHealth = 1000;
    @NotNull
    private EntityModelDisplay modelDisplay;

}
