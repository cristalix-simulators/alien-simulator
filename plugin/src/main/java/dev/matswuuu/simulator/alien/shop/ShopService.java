package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.shop.config.ShopCategoryDefinition;
import dev.matswuuu.simulator.alien.shop.config.ShopConfig;
import dev.matswuuu.simulator.alien.shop.config.ShopDefinition;
import dev.matswuuu.simulator.alien.shop.config.ShopProductDefinition;
import dev.matswuuu.simulator.alien.shop.handler.ShopHandler;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class ShopService {

    private final Map<String, Shop> shops = new HashMap<>();
    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService<?> playerService;
    private final Set<ShopHandler> shopHandlers;

    public ShopService(GameObjectService gameObjectService,
                       SimulatorPlayerService<?> playerService,
                       Set<ShopHandler> shopHandlers,
                       ConfigSupplier<ShopConfig> shopConfig) {
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.shopHandlers = shopHandlers;
        init(shopConfig.get());
        shopConfig.onReload(_ -> shops.clear(), this::init);
    }

    private void init(ShopConfig shopConfig) {
        for (ShopDefinition shopDefinition : shopConfig.getShops()) {
            Shop shop = new Shop();
            shop.setId(shopDefinition.getId());
            shop.setDisplayName(shopDefinition.getDisplayName());
            shop.setPaymentResources(shopDefinition.getPaymentResources());
            List<ShopCategory> categories = new ArrayList<>();
            shop.setCategories(categories);

            shops.put(shop.getId(), shop);

            for (ShopCategoryDefinition categoryDefinition : shopDefinition.getCategories()) {
                ShopCategory shopCategory = new ShopCategory();
                categories.add(shopCategory);

                shopCategory.setDisplayName(categoryDefinition.getDisplayName());
                List<ShopProduct> products = new ArrayList<>();
                shopCategory.setProducts(products);

                for (ShopProductDefinition productDefinition : categoryDefinition.getProducts()) {
                    ShopProduct shopProduct = new ShopProduct();
                    products.add(shopProduct);

                    GameObject gameObject = gameObjectService.create(productDefinition.getName());
                    shopProduct.setGameObject(gameObject);
                    shopProduct.setQuantity(productDefinition.getQuantity());
                    Set<GameResource> resourcePrice = productDefinition.getPrice().entrySet().stream()
                            .map(e -> {
                                GameResource resource = gameObjectService.create(e.getKey());
                                resource.setValue(new BigNumber(e.getValue()));
                                return resource;
                            })
                            .collect(Collectors.toSet());
                    shopProduct.setResourcePrice(resourcePrice);
                }
            }
        }
    }

    public Optional<Shop> getShop(String shopId) {
        return Optional.ofNullable(shops.get(shopId));
    }

    public CompletableFuture<String> buy(AlienSimulatorPlayer simulatorPlayer,
                                         ShopProduct product) {
        if (!playerService.hasEnoughItems(simulatorPlayer, product.getResourcePrice())) {
            return CompletableFuture.completedFuture("Недостаточно ресурсов");
        }

        for (ShopHandler handler : shopHandlers) {
            boolean succeed = handler.proceedPurchase(simulatorPlayer, product);
            if (succeed) {
                playerService.takeItems(simulatorPlayer, product.getResourcePrice());
                return CompletableFuture.completedFuture("");
            }
        }

        throw new IllegalStateException("No shop handler proceed purchase");
    }

}
