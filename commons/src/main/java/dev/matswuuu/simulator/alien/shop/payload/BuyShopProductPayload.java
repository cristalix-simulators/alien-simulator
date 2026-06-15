package dev.matswuuu.simulator.alien.shop.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class BuyShopProductPayload {

    private String shopId;
    private String productName;

}
