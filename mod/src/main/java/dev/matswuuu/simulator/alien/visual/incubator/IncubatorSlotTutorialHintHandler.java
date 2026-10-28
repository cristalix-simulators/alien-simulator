package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.incubator.IncubatorSlotHintData;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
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
                                           IncubatorSlotData.SlotType slotType,
                                           boolean anyIfNotFound) {
        Optional<IncubatorSlot> result = incubatorSlotManager.getSlots().values().stream()
                .filter(slot -> slot.getData().isAvailable())
                .filter(slot -> hints.values().stream()
                        .noneMatch(hint -> hint.getTargetElement() == slot))
                .filter(slot -> (slot.getData().getOccupant() == null) == empty)
                .filter(slot -> slot.getData().getSlotType() == slotType)
                .findFirst();
        if (result.isPresent() || !anyIfNotFound) {
            return result;
        }

        return incubatorSlotManager.getSlots().values().stream()
                .filter(slot -> slot.getData().isAvailable())
                .filter(slot -> slot.getData().getSlotType() == slotType)
                .findFirst();
    }

    @Override
    public void showHint(IncubatorSlotHintData hintData) {
        removeHint(hintData);
        getSlot(hintData.isEmpty(), hintData.getSlotType(), hintData.isAnyIfNotFound())
                .ifPresent(slot -> {
                    WorldHintElement element = new WorldHintElement("incubator");
                    element.setTargetElement(slot);
                    element.setText(hintData.getText());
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
