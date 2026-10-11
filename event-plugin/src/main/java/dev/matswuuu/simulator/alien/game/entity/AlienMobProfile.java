package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class AlienMobProfile {

    private String displayName;
    private EntityModelDisplay modelDisplay;
    private double maxHealth;
    private double damage;
    private double movementSpeed;
    private double followRange;
    private double knockbackResistance;

}
