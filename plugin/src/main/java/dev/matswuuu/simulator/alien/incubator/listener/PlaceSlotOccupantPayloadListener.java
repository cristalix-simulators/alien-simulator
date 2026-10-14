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
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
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
        UUID objectId = payload.getObjectId();

        GameObject item = playerInventory.getItems().values().stream()
                .filter(v -> v instanceof IdentifiableGameObject)
                .filter(v -> ((IdentifiableGameObject) v).getId().equals(objectId))
                .findFirst()
                .orElse(null);
        if (item instanceof AlienEgg egg) {
            IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId())
                    .orElseThrow(() -> new IllegalStateException("Incubator slot not found"));
            placeEgg(simulatorPlayer, incubatorSlot, egg);
        } else if (item instanceof Alien alien) {
            FactorySlot factorySlot = simulatorPlayer.getFactorySlot(payload.getSlotId())
                    .orElseThrow(() -> new IllegalStateException("Factory slot not found"));
            placeAlien(simulatorPlayer, factorySlot, alien);
        }
    }

    private void placeEgg(AlienSimulatorPlayer simulatorPlayer,
                          IncubatorSlot incubatorSlot,
                          AlienEgg egg) {
        String worldId = incubatorSlot.getWorldId();
        if (!eggHatchingService.isPlacementAllowed(egg, worldId)) {
            throw new IllegalStateException("Egg %s cannot be placed in world %s"
                    .formatted(egg.getName(), worldId));
        }

        incubatorService.placeEgg(simulatorPlayer, egg, incubatorSlot);
    }

    private void placeAlien(AlienSimulatorPlayer simulatorPlayer,
                            FactorySlot factorySlot,
                            Alien alien) {
        String worldId = factorySlot.getWorldId();
        if (!eggHatchingService.isPlacementAllowed(alien, worldId)) {
            throw new IllegalStateException("Alien %s cannot be placed in world %s"
                    .formatted(alien.getName(), worldId));
        }

        incubatorService.placeAlien(simulatorPlayer, alien, factorySlot);
    }

}
