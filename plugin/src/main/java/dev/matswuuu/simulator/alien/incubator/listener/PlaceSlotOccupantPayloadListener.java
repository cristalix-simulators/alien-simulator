package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.PlaceSlotOccupantPayload;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.UUID;

public class PlaceSlotOccupantPayloadListener
        implements PayloadListener<PlaceSlotOccupantPayload> {

    private final IncubatorService incubatorService;

    public PlaceSlotOccupantPayloadListener(IncubatorService incubatorService) {
        this.incubatorService = incubatorService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.PLACE_SLOT_OCCUPANT;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull PlaceSlotOccupantPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        AlienPlayerInventory playerInventory = simulatorPlayer.getInventory();
        IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId())
                .orElseThrow(() -> new IllegalStateException("Incubator slot not found"));
        UUID objectId = payload.getObjectId();

        Optional<GameEgg> egg = playerInventory.getItem(objectId);
        if (egg.isPresent()) {
            incubatorService.placeEgg(simulatorPlayer, egg.get(), incubatorSlot);
            return;
        }
        Optional<Alien> alien = playerInventory.getAlien(objectId);
        if (alien.isPresent()) {
            return;
        }
    }

}
