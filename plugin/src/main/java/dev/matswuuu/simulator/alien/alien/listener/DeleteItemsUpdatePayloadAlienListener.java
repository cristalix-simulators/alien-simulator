package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.game.PlayerService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class DeleteItemsUpdatePayloadAlienListener
        implements PayloadListener<DeleteItemsUpdatePayload> {

    private final PlayerService playerService;

    public DeleteItemsUpdatePayloadAlienListener(PlayerService playerService) {
        this.playerService = playerService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull DeleteItemsUpdatePayload payload) {
        if (!"alien".equals(payload.getPageId())) return;
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        playerService.deleteAliens(simulatorPlayer, payload.getItemIds());
    }

}
