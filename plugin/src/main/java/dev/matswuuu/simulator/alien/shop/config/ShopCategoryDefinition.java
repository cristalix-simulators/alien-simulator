package dev.matswuuu.simulator.alien.shop.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ShopCategoryDefinition {

    @NotBlank
    private String displayName;
    @NotEmpty
    private List<ShopProductDefinition> products;

}
