package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import lombok.Builder;
import lombok.Data;

/**
 * Per-mob tuning for an {@link AbstractEntity}.
 *
 * <p>Profiles are applied <em>after</em> construction through
 * {@link AbstractEntity#applyProfile(AlienMobProfile)}, because two virtual methods
 * ({@code initAttributes()} and {@code r()}) are invoked from within {@code super(world)} and
 * therefore cannot see subclass state.
 *
 * <p>{@link #movementSpeed} is the final attribute value, not a multiplier, so callers do not
 * have to know the vanilla base value.
 */
@Data
@Builder
public class AlienMobProfile {

    private String displayName;
    private EntityModelDisplay modelDisplay;
    private double maxHealth;
    private double damage;
    private double movementSpeed;
    private double followRange;
    private double knockbackResistance;

    /**
     * @return a profile with neutral defaults, suitable for a basic hostile alien
     */
    public static AlienMobProfile defaults() {
        return AlienMobProfile.builder()
                .maxHealth(20.0)
                .damage(3.0)
                .movementSpeed(0.28)
                .followRange(32.0)
                .knockbackResistance(0.0)
                .build();
    }

}
