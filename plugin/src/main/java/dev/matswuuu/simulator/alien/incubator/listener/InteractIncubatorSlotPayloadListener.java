package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.InteractIncubatorSlotPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.confimation.data.Confirmation;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class InteractIncubatorSlotPayloadListener
        implements PayloadListener<InteractIncubatorSlotPayload> {

    private final IncubatorService incubatorService;
    private final IncubatorSlotMenu incubatorSlotMenu;

    public InteractIncubatorSlotPayloadListener(IncubatorService incubatorService,
                                                IncubatorSlotMenu incubatorSlotMenu) {
        this.incubatorService = incubatorService;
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
            if (payload.isShift()) {
                removeEgg(simulatorPlayer, incubatorSlot);
            } else {
                incubatorSlotMenu.openEggInfo(simulatorPlayer, incubatorSlot);
            }
        } else if (incubatorSlot.getAlien() != null) {
            if (payload.isShift()) {
                incubatorService.removeOccupant(simulatorPlayer, incubatorSlot);
            } else {

            }
        } else {
            incubatorSlotMenu.openPlace(simulatorPlayer, incubatorSlot);
        }
    }

    private void removeEgg(AlienSimulatorPlayer simulatorPlayer, IncubatorSlot incubatorSlot) {
        Confirmation confirmation = Confirmation.builder()
                .message("§cВы уверены, что хотите забрать яйцо? Время вылупления сбросится!")
                .backgroundColor(Palette.GRAY_DARK_62)
                .onPlayerChoice(confirmed -> {
                    if (confirmed) {
                        incubatorService.removeOccupant(simulatorPlayer, incubatorSlot);
                    }
                })
                .build();
        Wada.get().getConfirmationDialog().show(confirmation, simulatorPlayer.getPlayer());
    }

}
