package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.PlaceSlotOccupantPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class PlaceSlotOccupantPayloadListener
        implements PayloadListener<PlaceSlotOccupantPayload> {

    private final EggHatchingService eggHatchingService;
    private final IncubatorService incubatorService;

    public PlaceSlotOccupantPayloadListener(EggHatchingService eggHatchingService,
                                            IncubatorService incubatorService) {
        this.eggHatchingService = eggHatchingService;
        this.incubatorService = incubatorService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.PLACE_SLOT_OCCUPANT;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull PlaceSlotOccupantPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId()).orElse(null);
        FactorySlot factorySlot = simulatorPlayer.getFactorySlot(payload.getSlotId()).orElse(null);
        UUID objectId = payload.getObjectId();

        AlienEgg egg = playerInventory.getItems(AlienEgg.class).stream()
                .filter(item -> item.getId().equals(objectId))
                .findFirst()
                .orElse(null);
        if (egg != null) {
            if (incubatorSlot == null) {
                throw new IllegalStateException("Incubator slot not found");
            }
            requirePlacementAllowed(egg, incubatorSlot.getWorldId());
            incubatorService.placeEgg(simulatorPlayer, egg, incubatorSlot);
            return;
        }

        Alien alien = playerInventory.getItems(Alien.class).stream()
                .filter(item -> item.getId().equals(objectId))
                .findFirst()
                .orElse(null);
        if (alien != null) {
            if (factorySlot == null) {
                throw new IllegalStateException("Factory slot not found");
            }
            requirePlacementAllowed(alien, factorySlot.getWorldId());
            incubatorService.placeAlien(simulatorPlayer, alien, factorySlot);
        }
    }

    private void requirePlacementAllowed(AlienEgg egg, String worldId) {
        if (!eggHatchingService.isPlacementAllowed(egg, worldId)) {
            throw new IllegalStateException("Egg %s cannot be placed in world %s"
                    .formatted(egg.getName(), worldId));
        }
    }

    private void requirePlacementAllowed(Alien alien, String worldId) {
        if (!eggHatchingService.isPlacementAllowed(alien, worldId)) {
            throw new IllegalStateException("Alien %s cannot be placed in world %s"
                    .formatted(alien.getName(), worldId));
        }
    }

}
