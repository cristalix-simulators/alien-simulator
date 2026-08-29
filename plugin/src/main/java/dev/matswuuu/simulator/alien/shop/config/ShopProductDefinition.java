package dev.matswuuu.simulator.alien.shop.config;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Data
public class ShopProductDefinition {

    @NotBlank
    private String name;
    @NotNull
    private BigNumber quantity = new BigNumber(1);
    @NotEmpty
    private Map<@NotBlank String, @Positive Long> price;

}
