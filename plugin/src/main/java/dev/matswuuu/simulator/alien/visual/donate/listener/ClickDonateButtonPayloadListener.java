package dev.matswuuu.simulator.alien.visual.donate.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.visual.donate.ClickDonateButtonPayload;
import dev.matswuuu.simulator.alien.visual.donate.DonateButton;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class ClickDonateButtonPayloadListener
        implements PayloadListener<ClickDonateButtonPayload> {

    private final DonateButtonManager donateButtonManager;

    public ClickDonateButtonPayloadListener(DonateButtonManager donateButtonManager) {
        this.donateButtonManager = donateButtonManager;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.CLICK_DONATE_BUTTON;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull ClickDonateButtonPayload payload) {
        DonateButton donateButton = donateButtonManager.getButton(payload.getButtonId())
                .orElseThrow(() -> new IllegalStateException("Donate button not found"));
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        donateButton.click(simulatorPlayer);
    }

}
