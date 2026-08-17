package dev.matswuuu.simulator.alien.game.entity.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class EntityConfig {

    @NotEmpty
    private Set<RespawnableEntityDefinition> entities;

}
