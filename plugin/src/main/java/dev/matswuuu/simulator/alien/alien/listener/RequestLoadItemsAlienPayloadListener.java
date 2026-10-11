package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.InventoryMenu;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class RequestLoadItemsAlienPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private final InventoryMenu inventoryMenu;

    public RequestLoadItemsAlienPayloadListener(InventoryMenu inventoryMenu) {
        this.inventoryMenu = inventoryMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, RequestLoadItemsPayload payload) {
        if (!"alien".equals(payload.getPageId())) return;

        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        inventoryMenu.loadItems(
                simulatorPlayer,
                payload.getPageId(),
                -1,
                payload.getOffset(),
                payload.getSortSettings()
        );
    }

}
