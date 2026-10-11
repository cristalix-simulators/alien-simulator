package dev.matswuuu.simulator.alien.game.entity.config;

import dev.matswuuu.simulator.alien.game.entity.AlienMobProfile;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.bukkit.entity.EntityType;

@Data
public class EntityDefinition {

    @NotNull
    private EntityType type;
    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    private int maxHealth;
    private int damage;
    private double movementSpeed = 0.3;
    private double knockbackResistance;
    private double followRange = 32.0;
    private EntityModelDisplay modelDisplay;

}
