package dev.matswuuu.simulator.alien.shop.config;

import dev.matswuuu.simulator.alien.shop.Shop;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class ShopConfig {

    @NotEmpty
    private Set<ShopDefinition> shops;

}
