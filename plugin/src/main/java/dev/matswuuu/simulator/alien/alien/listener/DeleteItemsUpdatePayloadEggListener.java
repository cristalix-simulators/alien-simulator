package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.AutoIncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import dev.matswuuu.simulator.shop.PlayerShopStore;
import dev.matswuuu.simulator.shop.Shop;
import dev.matswuuu.simulator.shop.ShopCategory;
import dev.matswuuu.simulator.shop.ShopProduct;
import dev.matswuuu.simulator.shop.ShopService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Deletes eggs from the player's inventory, unless the deletion would leave the player
 * unable to ever get a new egg: no alien to earn money with, no egg left to hatch one
 * and not enough resources to buy even the cheapest egg.
 */
@Slf4j
public class DeleteItemsUpdatePayloadEggListener
        implements PayloadListener<DeleteItemsUpdatePayload> {

    private final AlienSimulatorPlayerService playerService;
    private final ShopService shopService;

    public DeleteItemsUpdatePayloadEggListener(AlienSimulatorPlayerService playerService,
                                               ShopService shopService) {
        this.playerService = playerService;
        this.shopService = shopService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull DeleteItemsUpdatePayload payload) {
        if (!AlienEgg.TYPE.equals(payload.getPageId())) return;
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Set<UUID> itemIds = Set.copyOf(payload.getItemIds());

        if (!canProgressAfterDeletion(simulatorPlayer, itemIds)) {
            NotificationService.send(simulatorPlayer, AlienI18n.EGG_DELETE_LAST);
            log.info("Denied egg deletion that would block progression. playerId={}, eggIds={}",
                    simulatorPlayer.getId(), itemIds);
            return;
        }

        playerService.takeItemsByIds(simulatorPlayer, itemIds);
    }

    private boolean canProgressAfterDeletion(AlienSimulatorPlayer simulatorPlayer, Set<UUID> deletedIds) {
        return hasAlien(simulatorPlayer)
                || hasRemainingEgg(simulatorPlayer, deletedIds)
                || canAffordAnyEgg(simulatorPlayer);
    }

    private boolean hasAlien(AlienSimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.getInventory().getItems(Alien.TYPE).isEmpty()) return true;

        for (FactorySlot slot : simulatorPlayer.getFactorySlots().values()) {
            if (slot.getAlien() != null) return true;
        }
        for (IncubatorSlot slot : simulatorPlayer.getIncubatorSlots().values()) {
            if (slot.getAlien() != null) return true;
        }
        for (AutoIncubatorSlot slot : simulatorPlayer.getAutoIncubatorSlots().values()) {
            if (!slot.getOutputAliens().isEmpty()) return true;
        }
        return false;
    }

    /**
     * Eggs that are already growing in an incubator are counted too, since they hatch into an alien.
     */
    private boolean hasRemainingEgg(AlienSimulatorPlayer simulatorPlayer, Set<UUID> deletedIds) {
        List<AlienEgg> inventoryEggs = simulatorPlayer.getInventory().getItems(AlienEgg.TYPE, AlienEgg.class);
        for (AlienEgg egg : inventoryEggs) {
            if (!deletedIds.contains(egg.getId())) return true;
        }

        for (IncubatorSlot slot : simulatorPlayer.getIncubatorSlots().values()) {
            if (slot.getEgg() != null) return true;
        }
        for (AutoIncubatorSlot slot : simulatorPlayer.getAutoIncubatorSlots().values()) {
            if (slot.getStoredEggsCount() > 0) return true;
        }
        return false;
    }

    /**
     * Checking every egg product is the same as checking the cheapest one, but it also
     * works when egg prices use different currencies.
     */
    private boolean canAffordAnyEgg(AlienSimulatorPlayer simulatorPlayer) {
        for (Shop shop : shopService.getShops()) {
            for (ShopCategory category : shop.getCategories()) {
                for (ShopProduct product : category.getProducts()) {
                    if (!(product.getGameObject() instanceof AlienEgg egg)) continue;

                    String productId = PlayerShopStore.key(shop.getId(), egg.getName());
                    BigNumber bought = simulatorPlayer.getShopStore().getBought(productId);
                    if (product.isLimitExceeded(bought)) continue;

                    if (canAfford(simulatorPlayer.getInventory(), product)) return true;
                }
            }
        }
        return false;
    }

    private boolean canAfford(SimulatorPlayerInventory inventory, ShopProduct product) {
        List<GameObject> owned = inventory.getItems(GameObject.class);
        for (GameObject price : product.getPrice()) {
            BigNumber required = quantityOf(price);
            BigNumber available = owned.stream()
                    .filter(item -> item instanceof CountableItem)
                    .filter(item -> Objects.equals(item.getStackKey(), price.getStackKey()))
                    .findFirst()
                    .map(this::quantityOf)
                    .orElse(BigNumber.ZERO);
            if (available.lessThan(required)) return false;
        }
        return true;
    }

    private BigNumber quantityOf(GameObject gameObject) {
        BigNumber quantity = ((CountableItem) gameObject).getQuantity();
        return quantity == null ? BigNumber.ZERO : quantity;
    }

}
