package dev.matswuuu.simulator.alien.game.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class RequestLoadItemsOtherPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private final MessageService messageService;

    public RequestLoadItemsOtherPayloadListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!"other".equals(payload.getPageId())) return;

        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        List<GameObject> items = simulatorPlayer.getInventory().getItems(SimulatorPlayerInventory.OTHER);
        payload.setCount(items.size());
        payload.setItems(items);
        messageService.send(player, "sim:inv-items-res", payload);
    }

}
