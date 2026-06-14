package dev.matswuuu.simulator.alien.shop;

import lombok.Data;

import java.util.List;

@Data
public class ShopCategory {

    private String displayName;
    private List<ShopProduct> products;

}
