package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.InteractIncubatorSlotPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class InteractIncubatorSlotPayloadListener
        implements PayloadListener<InteractIncubatorSlotPayload> {

    private final IncubatorSlotMenu incubatorSlotMenu;

    public InteractIncubatorSlotPayloadListener(IncubatorSlotMenu incubatorSlotMenu) {
        this.incubatorSlotMenu = incubatorSlotMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.INTERACT_INCUBATOR_SLOT;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull InteractIncubatorSlotPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId())
                .orElseThrow(() -> new IllegalStateException("Unknow slot"));

        if (incubatorSlot.getEgg() != null) {
            incubatorSlotMenu.openEggInfo(simulatorPlayer, incubatorSlot);
            return;
        }

        Alien alien = incubatorSlot.getAlien();
        if (alien == null) {
            alien = simulatorPlayer.getFactorySlot(payload.getSlotId())
                    .map(FactorySlot::getAlien)
                    .orElse(null);
        }
        if (alien != null) {
            incubatorSlotMenu.openAlienInfo(simulatorPlayer, incubatorSlot.getDisplayName(),
                    incubatorSlot.getSlotId(), alien);
            return;
        }

        incubatorSlotMenu.openPlace(simulatorPlayer, incubatorSlot);
    }

}
