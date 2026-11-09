package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.player.inventory.DeleteItemsUpdatePayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class DeleteItemsUpdatePayloadEggListener
        implements PayloadListener<DeleteItemsUpdatePayload> {

    private final AlienSimulatorPlayerService playerService;

    public DeleteItemsUpdatePayloadEggListener(AlienSimulatorPlayerService playerService) {
        this.playerService = playerService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:inv-delete";
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull DeleteItemsUpdatePayload payload) {
        if (!AlienEgg.TYPE.equals(payload.getPageId())) return;
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        playerService.takeItemsByIds(simulatorPlayer, payload.getItemIds());
    }

}
