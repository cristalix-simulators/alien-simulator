package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class DeleteItemsUpdatePayloadAlienListener
        implements PayloadListener<DeleteItemsUpdatePayload> {

    private final AlienService alienService;

    public DeleteItemsUpdatePayloadAlienListener(AlienService alienService) {
        this.alienService = alienService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull DeleteItemsUpdatePayload payload) {
        if (!"alien".equals(payload.getPageId())) return;
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        alienService.deleteAliens(simulatorPlayer, payload.getItemIds());
    }

}
