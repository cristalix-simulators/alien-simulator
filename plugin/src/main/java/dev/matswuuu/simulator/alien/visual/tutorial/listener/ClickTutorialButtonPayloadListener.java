package dev.matswuuu.simulator.alien.visual.tutorial.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.visual.tutorial.ClickTutorialButtonPayload;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButton;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class ClickTutorialButtonPayloadListener
        implements PayloadListener<ClickTutorialButtonPayload> {

    private final TutorialButtonManager tutorialButtonManager;

    public ClickTutorialButtonPayloadListener(TutorialButtonManager tutorialButtonManager) {
        this.tutorialButtonManager = tutorialButtonManager;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.CLICK_TUTORIAL_BUTTON;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull ClickTutorialButtonPayload payload) {
        TutorialButton tutorialButton = tutorialButtonManager.getButton(payload.getButtonId())
                .orElseThrow(() -> new IllegalStateException("Tutorial button not found"));
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        tutorialButton.click(simulatorPlayer);
    }

}
