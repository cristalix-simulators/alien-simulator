package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorSlotMenu;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public class InteractIncubatorSlotPayloadListener
        implements PayloadListener<InteractIncubatorSlotPayload> {

    private final IncubatorSlotMenu incubatorSlotMenu;
    private final AutoIncubatorSlotMenu autoIncubatorSlotMenu;

    public InteractIncubatorSlotPayloadListener(IncubatorSlotMenu incubatorSlotMenu,
                                                AutoIncubatorSlotMenu autoIncubatorSlotMenu) {
        this.incubatorSlotMenu = incubatorSlotMenu;
        this.autoIncubatorSlotMenu = autoIncubatorSlotMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.INTERACT_INCUBATOR_SLOT;
    }

    @Override
    public void onMessage(@NotNull Player player,
                          @NonNull InteractIncubatorSlotPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        int slotId = payload.getSlotId();
        Optional<AutoIncubatorSlot> autoIncubatorSlot = simulatorPlayer.getAutoIncubatorSlot(slotId);
        if (autoIncubatorSlot.isPresent()) {
            autoIncubatorSlotMenu.open(simulatorPlayer, autoIncubatorSlot.get());
            return;
        }

        Optional<IncubatorSlot> incubatorSlot = simulatorPlayer.getIncubatorSlot(slotId);
        Optional<FactorySlot> factorySlot = simulatorPlayer.getFactorySlot(slotId);
        Slot slot = incubatorSlot.map(s -> (Slot) s)
                .or(() -> factorySlot.map(s -> (Slot) s))
                .orElseThrow(() -> new IllegalStateException("Unknown slot"));

        if (incubatorSlot.isPresent() && incubatorSlot.get().getEgg() != null) {
            incubatorSlotMenu.openEggInfo(simulatorPlayer, incubatorSlot.get());
            return;
        }

        Alien alien = incubatorSlot.map(IncubatorSlot::getAlien)
                .or(() -> factorySlot.map(FactorySlot::getAlien))
                .orElse(null);
        if (alien != null) {
            incubatorSlotMenu.openAlienInfo(simulatorPlayer, slot, alien);
            return;
        }

        incubatorSlotMenu.openPlace(simulatorPlayer, slot);
    }

}
