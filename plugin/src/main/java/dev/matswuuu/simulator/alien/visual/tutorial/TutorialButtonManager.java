package dev.matswuuu.simulator.alien.visual.tutorial;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

public class TutorialButtonManager {

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;

    public TutorialButtonManager(VisualObjectService visualObjectService,
                                 SimulatorWorldService worldService,
                                 ConfigSupplier<TutorialButtonConfig> tutorialButtonConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        init(tutorialButtonConfig.get());
    }

    private void init(TutorialButtonConfig tutorialButtonConfig) {
        if (tutorialButtonConfig.getButtons() == null) {
            return;
        }
        for (TutorialButtonDefinition button : tutorialButtonConfig.getButtons()) {
            Location location = worldService.requireLocation(button.getLocation());
            TutorialButton tutorialButton = new TutorialButton(location);
            tutorialButton.setLocationAndRotation(location);
            visualObjectService.addVisualObjects(tutorialButton);
        }
    }

}
