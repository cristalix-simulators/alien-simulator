package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.incubator.IncubatorSlotHintData;
import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * Highlights the incubator slot selected by {@link IncubatorSlotManager#getSlot(boolean, boolean, boolean)}.
 */
public class IncubatorSlotTutorialHintHandler implements TutorialHintHandler<IncubatorSlotHintData> {

    public static final String ID = "incubator-slot";

    private final Map<IncubatorSlotHintData, WorldHintElement> hints = new HashMap<>();
    private final IncubatorSlotManager incubatorSlotManager;

    public IncubatorSlotTutorialHintHandler(IncubatorSlotManager incubatorSlotManager) {
        this.incubatorSlotManager = incubatorSlotManager;
    }

    @Override
    public void showHint(IncubatorSlotHintData hintData) {
        removeHint(hintData);

        incubatorSlotManager.getSlot(hintData.isEmpty(), hintData.isFactory(), hintData.isAnyIfNotFound())
                .ifPresent(slot -> {
                    WorldHintElement element = new WorldHintElement();
                    element.setTargetElement(slot);
                    element.getText()
                            .setValue(hintData.getText());
                    element.start();
                    hints.put(hintData, element);
                });
    }

    @Override
    public void removeHint(IncubatorSlotHintData hintData) {
        WorldHintElement element = hints.remove(hintData);
        if (element != null) {
            element.remove();
        }
    }

}
