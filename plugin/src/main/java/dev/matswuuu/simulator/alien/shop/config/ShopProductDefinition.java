package dev.matswuuu.simulator.alien.shop.config;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Data
public class ShopProductDefinition {

    @NotBlank
    private String name;
    @NotEmpty
    private Map<String, Long> price;

}
