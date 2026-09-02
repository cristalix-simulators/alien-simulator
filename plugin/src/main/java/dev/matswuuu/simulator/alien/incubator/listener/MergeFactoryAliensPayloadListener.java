package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.MergeFactoryAliensPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public class MergeFactoryAliensPayloadListener
        implements PayloadListener<MergeFactoryAliensPayload> {

    private final IncubatorService incubatorService;

    public MergeFactoryAliensPayloadListener(IncubatorService incubatorService) {
        this.incubatorService = incubatorService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.MERGE_FACTORY_ALIENS;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull MergeFactoryAliensPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        int firstSlotId = payload.getFirstSlotId();
        int secondSlotId = payload.getSecondSlotId();
        if (firstSlotId == secondSlotId) {
            return;
        }

        FactorySlot first = simulatorPlayer.getFactorySlot(firstSlotId).orElse(null);
        FactorySlot second = simulatorPlayer.getFactorySlot(secondSlotId).orElse(null);
        if (first == null || second == null
                || !Objects.equals(first.getWorldId(), second.getWorldId())) {
            return;
        }

        incubatorService.mergeFactorySlots(simulatorPlayer, first, second);
    }

}
