package dev.matswuuu.simulator.alien.shop.payload;

import dev.matswuuu.simulator.alien.shop.ShopDefinition;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.Set;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenShopMenuPayload {

    private ShopDefinition shopDefinition;
    private Collection<GameResource> playerResources;

}
