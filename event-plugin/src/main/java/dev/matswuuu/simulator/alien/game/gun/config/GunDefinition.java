package dev.matswuuu.simulator.alien.game.gun.config;

import dev.matswuuu.config.bukkit.itemstack.ItemStackProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;

@Data
public class GunDefinition {

    @NotBlank
    private String id;
    private int damage;
    private double range;
    private Duration cooldown;
    private double projectileSpeed;
    private double spread;
    @NotNull
    private ItemStackProperties itemStack;

}
