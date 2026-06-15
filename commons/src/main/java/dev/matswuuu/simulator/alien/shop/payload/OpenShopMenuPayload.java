package dev.matswuuu.simulator.alien.shop.payload;

import dev.matswuuu.simulator.alien.shop.Shop;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenShopMenuPayload {

    private Shop shop;
    private Collection<GameResource> playerResources;

}
