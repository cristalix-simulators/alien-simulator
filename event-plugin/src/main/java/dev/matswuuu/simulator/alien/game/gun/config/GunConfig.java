package dev.matswuuu.simulator.alien.game.gun.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class GunConfig {

    @NotEmpty
    private Set<GunDefinition> guns;

}
