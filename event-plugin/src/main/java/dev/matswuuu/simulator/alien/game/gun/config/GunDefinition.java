package dev.matswuuu.simulator.alien.game.gun.config;

import dev.matswuuu.config.bukkit.itemstack.ItemStackProperties;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GunDefinition {

    @NotBlank
    private String id;
    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    private String description;
    private int damage;
    private double range;
    private double cooldown;
    private double fireRate;
    private double projectileSpeed;
    private double spread;
    private int magazineSize;
    private double reloadTime;
    @NotNull
    private ModelDisplay modelDisplay;
    @NotNull
    private ItemStackProperties itemStack;

}
