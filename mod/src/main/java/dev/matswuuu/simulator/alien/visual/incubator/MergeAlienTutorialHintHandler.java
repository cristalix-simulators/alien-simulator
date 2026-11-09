package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.incubator.MergeAlienHintData;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.tutorial.handler.TutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.WorldHintElement;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Points at a pair of factory aliens that can be merged: first at the alien to select, then at the alien
 * to merge the selected one with. Unlike {@link IncubatorSlotTutorialHintHandler}, the target is not picked
 * once but follows slot updates and the factory selection.
 */
public class MergeAlienTutorialHintHandler implements TutorialHintHandler<MergeAlienHintData> {

    public static final String ID = "merge-alien";

    private final Map<MergeAlienHintData, ShownHint> hints = new HashMap<>();
    private final IncubatorSlotManager incubatorSlotManager;

    public MergeAlienTutorialHintHandler(IncubatorSlotManager incubatorSlotManager) {
        this.incubatorSlotManager = incubatorSlotManager;
        incubatorSlotManager.addChangeListener(this::refresh);
    }

    @Override
    public void showHint(MergeAlienHintData hintData) {
        removeHint(hintData);
        ShownHint shownHint = new ShownHint();
        hints.put(hintData, shownHint);
        refresh(hintData, shownHint);
    }

    @Override
    public void removeHint(MergeAlienHintData hintData) {
        ShownHint shownHint = hints.remove(hintData);
        if (shownHint != null) {
            shownHint.hide();
        }
    }

    private void refresh() {
        hints.forEach(this::refresh);
    }

    private void refresh(MergeAlienHintData hintData, ShownHint shownHint) {
        List<IncubatorSlot> factorySlots = getFactorySlots();
        IncubatorSlot selectedSlot = incubatorSlotManager.getSelectedSlot();

        if (selectedSlot != null && factorySlots.contains(selectedSlot)) {
            IncubatorSlot partner = findPartner(selectedSlot, factorySlots);
            if (partner != null) {
                shownHint.show(partner, textOrDefault(hintData.getMergeText(), hintData));
            } else {
                // Clicking another alien does nothing while this one is selected, so it has to be deselected first
                shownHint.show(selectedSlot, textOrDefault(hintData.getDeselectText(), hintData));
            }
            return;
        }

        for (IncubatorSlot slot : factorySlots) {
            if (findPartner(slot, factorySlots) != null) {
                shownHint.show(slot, hintData.getText());
                return;
            }
        }

        shownHint.hide();
    }

    /**
     * Available factory slots with an alien, in a stable order so the hint does not jump between equal pairs.
     */
    private List<IncubatorSlot> getFactorySlots() {
        return incubatorSlotManager.getSlots().values().stream()
                .filter(slot -> slot.getData().isAvailable())
                .filter(slot -> slot.getData().getSlotType() == IncubatorSlotData.SlotType.FACTORY)
                .filter(slot -> IncubatorSlotManager.alienOf(slot.getData()) != null)
                .sorted(Comparator.comparingInt(slot -> slot.getData().getSlotId()))
                .collect(Collectors.toList());
    }

    private static String textOrDefault(String text, MergeAlienHintData hintData) {
        return text != null ? text : hintData.getText();
    }

    private static IncubatorSlot findPartner(IncubatorSlot slot, List<IncubatorSlot> factorySlots) {
        Alien alien = IncubatorSlotManager.alienOf(slot.getData());
        for (IncubatorSlot other : factorySlots) {
            if (other == slot) continue;

            IncubatorSlotData otherData = other.getData();
            if (IncubatorSlotManager.canMerge(alien, IncubatorSlotManager.alienOf(otherData), otherData.getMaxTier())) {
                return other;
            }
        }
        return null;
    }

    private static class ShownHint {

        private WorldHintElement element;
        private IncubatorSlot target;
        private String text;

        void show(IncubatorSlot target, String text) {
            if (element != null && target == this.target && Objects.equals(text, this.text)) {
                return;
            }

            boolean created = element == null;
            if (created) {
                element = new WorldHintElement("merge-alien");
            }

            this.target = target;
            this.text = text;
            element.setTargetElement(target);
            element.setText(text);
            if (created) {
                element.start();
            }
        }

        void hide() {
            if (element == null) return;

            element.remove();
            element = null;
            target = null;
            text = null;
        }

    }

}
