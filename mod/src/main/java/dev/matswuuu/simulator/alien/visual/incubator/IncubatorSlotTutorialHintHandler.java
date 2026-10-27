package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.incubator.IncubatorSlotHintData;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.WorldHintElement;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class IncubatorSlotTutorialHintHandler implements TutorialHintHandler<IncubatorSlotHintData> {

    public static final String ID = "incubator-slot";

    private final Map<IncubatorSlotHintData, WorldHintElement> hints = new HashMap<>();
    private final IncubatorSlotManager incubatorSlotManager;

    public IncubatorSlotTutorialHintHandler(IncubatorSlotManager incubatorSlotManager) {
        this.incubatorSlotManager = incubatorSlotManager;
    }

    public Optional<IncubatorSlot> getSlot(boolean empty,
                                           boolean factory,
                                           boolean anyIfNotFound) {
        Optional<IncubatorSlot> result = incubatorSlotManager.getSlots().values().stream()
                .filter(slot -> slot.getData().isAvailable())
                .filter(slot -> hints.values().stream()
                        .noneMatch(hint -> hint.getTargetElement() == slot))
                .filter(slot -> (slot.getData().getOccupant() == null) == empty)
                .filter(slot -> slot.getData().isFactorySlot() == factory)
                .findFirst();
        if (result.isPresent() || !anyIfNotFound) {
            return result;
        }

        return incubatorSlotManager.getSlots().values().stream()
                .filter(slot -> slot.getData().isAvailable())
                .filter(slot -> !factory || slot.getData().isFactorySlot())
                .findFirst();
    }

    @Override
    public void showHint(IncubatorSlotHintData hintData) {
        removeHint(hintData);
        getSlot(hintData.isEmpty(), hintData.isFactory(), hintData.isAnyIfNotFound())
                .ifPresent(slot -> {
                    WorldHintElement element = new WorldHintElement("incubator");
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
