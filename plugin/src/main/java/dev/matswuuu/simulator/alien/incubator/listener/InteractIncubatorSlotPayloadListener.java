package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.InteractIncubatorSlotPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.LinkedHashSet;
import java.util.Set;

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
        IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId()).orElse(null);
        FactorySlot factorySlot = simulatorPlayer.getFactorySlot(payload.getSlotId()).orElse(null);

        if (incubatorSlot != null && incubatorSlot.getEgg() != null) {
            incubatorSlotMenu.openEggInfo(simulatorPlayer, incubatorSlot);
            return;
        }

        Alien alien = incubatorSlot != null ? incubatorSlot.getAlien() : null;
        if (alien == null && factorySlot != null) {
            alien = factorySlot.getAlien();
        }
        if (alien != null) {
            String displayName = incubatorSlot != null
                    ? incubatorSlot.getDisplayName() : factorySlot.getDisplayName();
            incubatorSlotMenu.openAlienInfo(simulatorPlayer, displayName,
                    payload.getSlotId(), alien);
            return;
        }

        Set<String> categories = new LinkedHashSet<>();
        if (incubatorSlot != null) {
            categories.add(AlienEgg.TYPE);
        }
        if (factorySlot != null) {
            categories.add(Alien.TYPE);
        }
        if (!categories.isEmpty()) {
            String displayName = incubatorSlot != null
                    ? incubatorSlot.getDisplayName() : factorySlot.getDisplayName();
            incubatorSlotMenu.openPlace(simulatorPlayer, displayName, payload.getSlotId(), categories);
            return;
        }

        throw new IllegalStateException("Unknow slot");
    }

}
