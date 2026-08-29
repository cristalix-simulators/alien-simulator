package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.shop.payload.BuyShopProductPayload;
import dev.matswuuu.simulator.alien.shop.payload.OpenShopMenuPayload;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
public class ShopMenu {

    private final ShopService shopService;
    private final MenuService menuService;
    private final MessageService messageService;

    public ShopMenu(ShopService shopService,
                    MenuService menuService,
                    MessageService messageService) {
        this.shopService = shopService;
        this.menuService = menuService;
        this.messageService = messageService;

        messageService.registerListener(
                AlienChannel.BUY_SHOP_PRODUCT, BuyShopProductPayload.class,
                this::buy
        );
    }

    public void open(SimulatorPlayer simulatorPlayer, String shopId) {
        Shop shop = shopService.getShop(shopId)
                .orElseThrow(() -> new IllegalStateException("Shop not found"));
        open(simulatorPlayer, shop);
    }

    public void open(SimulatorPlayer simulatorPlayer, Shop shop) {
        Set<GameResource> resources = simulatorPlayer.getInventory().getItems(GameResource.class).stream()
                .filter(resource -> shop.getPaymentResources().contains(resource.getName()))
                .collect(Collectors.toSet());

        var payload = new OpenShopMenuPayload(shop, resources);
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_SHOP_MENU, payload);
    }

    private void buy(Player player, BuyShopProductPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Shop shop = shopService.getShop(payload.getShopId())
                .orElseThrow(() -> new IllegalStateException("Shop not found"));
        ShopProduct product = shop.getProduct(payload.getProductName())
                .orElseThrow(() -> new IllegalStateException("Product not found"));

        shopService.buy(simulatorPlayer, product)
                .whenComplete((errorMessage, throwable) -> {
                    if (throwable != null) {
                        log.error("Failed to proceed shop purchase. payload={}", payload, throwable);
                        errorMessage = "Произошла ошибка при покупке";
                    }
                    open(simulatorPlayer, shop); // Update menu
                    menuService.showError(simulatorPlayer, errorMessage);
                });
    }

}
