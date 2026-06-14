package dev.matswuuu.simulator.alien.shop;

import lombok.Data;

import java.util.List;

@Data
public class ShopDefinition {

    private String id;
    private String displayName;
    private List<ShopCategory> categories;

}
