package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class ShopService {

    private final GameObjectService gameObjectService;
    private final ConfigSupplier<ShopConfig> shopConfig;

    public ShopService(GameObjectService gameObjectService,
                       ConfigSupplier<ShopConfig> shopConfig) {
        this.gameObjectService = gameObjectService;
        this.shopConfig = shopConfig;
        init(shopConfig.get());
        shopConfig.onReload(this::init);
    }

    private void init(ShopConfig shopConfig) {
        for (ShopDefinition shop : shopConfig.getShops()) {
            for (ShopCategory category : shop.getCategories()) {
                for (ShopProduct product : category.getProducts()) {
                    GameObject gameObject = gameObjectService.create(product.getName());
                    product.setGameObject(gameObject);
                    Set<GameResource> resourcePrice = product.getPrice().entrySet().stream()
                            .map(e -> {
                                GameResource resource = gameObjectService.create(e.getKey());
                                resource.setValue(e.getValue());
                                return resource;
                            })
                            .collect(Collectors.toSet());
                    product.setResourcePrice(resourcePrice);
                }
            }
        }
    }

    public Optional<ShopDefinition> getShopDefinition(String shopId) {
        return shopConfig.get().getShops().stream()
                .filter(shopDefinition -> shopDefinition.getId().equals(shopId))
                .findFirst();
    }

}
