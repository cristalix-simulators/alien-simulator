package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.SkipEggGrowingPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.resource.GameResourceService;
import dev.matswuuu.simulator.menu.MenuService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class SkipEggGrowingPayloadListener
        implements PayloadListener<SkipEggGrowingPayload> {

    private final DonateService donateService;

    public SkipEggGrowingPayloadListener(DonateService donateService) {
        this.donateService = donateService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.SKIP_EGG_GROWING;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull SkipEggGrowingPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        IncubatorSlot incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId())
                .orElseThrow(() -> new IllegalStateException("Incubator slot not found"));
        GameEgg egg = incubatorSlot.getEgg();
        if (egg == null) return;

        // TODO: fix?
    }

}
