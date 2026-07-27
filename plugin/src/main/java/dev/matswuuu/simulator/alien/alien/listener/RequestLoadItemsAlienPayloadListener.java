package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.inventory.RequestLoadItemsPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Collections;
import java.util.List;

public class RequestLoadItemsAlienPayloadListener
        implements PayloadListener<RequestLoadItemsPayload> {

    private static final int BATCH_SIZE = 100;
    private final MessageService messageService;

    public RequestLoadItemsAlienPayloadListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-items-req";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RequestLoadItemsPayload payload) {
        if (!"alien".equals(payload.getPageId())) return;

        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        List<Alien> aliens = simulatorPlayer.getInventory().getItems(Alien.class);
        List<Alien> send = getPage(aliens, payload.getOffset());
        payload.setCount(aliens.size());
        payload.setItems(send);
        messageService.send(player, "sim:inv-items-res", payload);
    }

    private <T> List<T> getPage(List<T> list, int offset) {
        if (offset >= list.size()) return Collections.emptyList();
        int toIndex = Math.min(offset + BATCH_SIZE, list.size());
        return list.subList(offset, toIndex);
    }

}
