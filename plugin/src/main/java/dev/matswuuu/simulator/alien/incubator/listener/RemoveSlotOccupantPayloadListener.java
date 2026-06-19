package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.RemoveSlotOccupantPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class RemoveSlotOccupantPayloadListener
        implements PayloadListener<RemoveSlotOccupantPayload> {

    private final IncubatorService incubatorService;

    public RemoveSlotOccupantPayloadListener(IncubatorService incubatorService) {
        this.incubatorService = incubatorService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.REMOVE_SLOT_OCCUPANT;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull RemoveSlotOccupantPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId())
                .orElseThrow(() -> new IllegalStateException("Incubator slot not found"));

        incubatorService.removeOccupant(simulatorPlayer, incubatorSlot);
    }

}
