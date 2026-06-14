package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.Data;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Data
public class ShopProduct {

    private String name;
    private Map<String, Long> price;

    private GameObject gameObject;
    private Set<GameResource> resourcePrice;
    @SuppressWarnings("unchecked")
    public <T extends GameObject> T getGameObject() {
        return (T) gameObject;
    }

    public boolean canBuy(Collection<GameResource> resources) {
        for (Map.Entry<String, Long> entry : price.entrySet()) {
            GameResource gameResource = resources.stream()
                    .filter(resource -> Objects.equals(resource.getName(), entry.getKey()))
                    .findFirst()
                    .orElse(null);
            if (gameResource == null || gameResource.getValue() < entry.getValue()) return false;
        }

        return true;
    }

}
