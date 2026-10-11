package dev.matswuuu.simulator.alien.starexpedition.config;

import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/**
 * Event-wide scoring for star-expedition.
 *
 * <p>Binds from {@code simulator.event.starExpedition}. Deliberately separate from
 * {@link dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig}: a kill is worth
 * points whether or not a tower exists, so the reward for killing one does not belong to the
 * tower that happens to be the loss condition.
 */
@Data
public class StarExpeditionConfig {

    @PositiveOrZero
    private int pointsPerAlien = 1;

}
