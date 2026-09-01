package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.alien.visual.HoverBox;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Keyboard;

import java.util.*;

public class IncubatorSlotManager implements VisualManager<IncubatorSlotData, IncubatorSlot> {

    private final Map<UUID, IncubatorSlot> slots = new HashMap<>();
    private final Map<UUID, HoverBox> hoverBoxes = new HashMap<>();

    private UUID selectedSlotId;

    private static boolean canMerge(Alien first, Alien second, int maxTier) {
        return first.getTier() + 1 <= maxTier && first.canMerge(second);
    }

    private HoverBox getHoveredBox() {
        return (HoverBox) BoundingBoxUtil.getClosestVisibleElement(hoverBoxes.values());
    }

    @Override
    public void init() {
        Enginex.registerEvent(GameTickPre.class, event -> {
            HoverBox hoveredSlot = getHoveredBox();
            for (Map.Entry<UUID, HoverBox> entry : hoverBoxes.entrySet()) {
                HoverBox hoverBox = entry.getValue();
                UUID key = entry.getKey();
                IncubatorSlot slot = slots.get(key);
                if (slot == null) return;

                if (Objects.equals(key, selectedSlotId)) {
                    hoverBox.setPlayerHover(true);
                    continue;
                }

                if (selectedSlotId == null || slot.getData().getOccupant() != null) {
                    hoverBox.setPlayerHover(hoverBox == hoveredSlot);
                }
            }
        });
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;

            HoverBox hoveredBox = getHoveredBox();
            if (hoveredBox == null) return;

            hoverBoxes.entrySet().stream()
                    .filter(e -> e.getValue() == hoveredBox)
                    .findFirst()
                    .ifPresent(e -> {
                        UUID clickedId = e.getKey();
                        IncubatorSlotData data = slots.get(clickedId).getData();

                        if (event.getButton() == 0) {
                            handleFactorySelection(clickedId, data);
                        } else if (event.getButton() == 1) {
                            InteractIncubatorSlotPayload payload = new InteractIncubatorSlotPayload(data.getSlotId());
                            MessageService.get().sendJson(AlienChannel.INTERACT_INCUBATOR_SLOT, payload);
                        }
                    });
        });

        IncubatorSlotPlaceMenu placeMenu = new IncubatorSlotPlaceMenu();
        IncubatorEggInfoMenu eggInfoMenu = new IncubatorEggInfoMenu();
        IncubatorAlienInfoMenu alienInfoMenu = new IncubatorAlienInfoMenu();
        AutoGrowerMenu autoGrowerMenu = new AutoGrowerMenu();

        MessageService.registerListener(
                OpenSlotPlaceMenuPayload.class, AlienChannel.OPEN_INCUBATOR_SLOT_PLACE_MENU,
                payload -> {
                    Set<String> categories = payload.getCategories();
                    String slotDisplayName = payload.getSlotDisplayName();
                    int slotId = payload.getSlotId();
                    placeMenu.open(categories, slotDisplayName, slotId);
                }
        );
        MessageService.registerListener(
                OpenSlotInfoMenuPayload.class, AlienChannel.OPEN_INCUBATOR_SLOT_INFO_MENU,
                payload -> {
                    String slotDisplayName = payload.getSlotDisplayName();
                    int slotId = payload.getSlotId();
                    double discount = payload.getDiscount();
                    AlienEgg egg =  payload.getEgg();
                    if (egg != null) {
                        eggInfoMenu.setEgg(slotDisplayName, slotId, discount, egg);
                        eggInfoMenu.open();
                        return;
                    }

                    Alien alien = payload.getAlien();
                    if (alien != null) {
                        alienInfoMenu.setAlien(slotDisplayName, slotId, alien);
                        alienInfoMenu.open();
                    }
                }
        );
        MessageService.registerListener(
                OpenAutoGrowerMenuPayload.class, AlienChannel.OPEN_AUTO_GROWER_MENU,
                payload -> {
                    String worldId = payload.getWorldId();
                    int maximumInputEggs = payload.getMaximumInputEggs();
                    autoGrowerMenu.setAvailable(payload.isAvailable());
                    autoGrowerMenu.setAutoMergeAvailable(payload.isAutoMergeAvailable());
                    autoGrowerMenu.setWorldId(worldId);
                    autoGrowerMenu.setMaximumInputEggs(maximumInputEggs);
                    autoGrowerMenu.open();
                }
        );
        MessageService.registerListener(
                UpdateAutoGrowerPayload.class, AlienChannel.UPDATE_AUTO_GROWER,
                payload -> {
                    if (!Objects.equals(autoGrowerMenu.getWorldId(), payload.getWorldId())) {
                        return;
                    }

                    autoGrowerMenu.setGrowerEnabled(payload.isEnabled());
                    autoGrowerMenu.setAutoMerge(payload.isAutoMerge());
                    autoGrowerMenu.updateStatics(payload.getIncubatorSlots(), payload.getGrowingEggs(), payload.getAliensDone());
                    autoGrowerMenu.reset();
                    autoGrowerMenu.manualLoadingAll();
                }
        );
    }

    @Override
    public String getType() {
        return IncubatorSlotData.TYPE;
    }

    @Override
    public IncubatorSlot getVisualObject(UUID id) {
        return slots.get(id);
    }

    @Override
    public void add(IncubatorSlotData visualData) {
        IncubatorSlot incubatorSlot = new IncubatorSlot(visualData);

        HoverBox hoverBox = new HoverBox()
                .setLabel("\uE3FF Открыть")
                .setSizeRender(new V3(1.55, 2, 1.55));
        hoverBox.registerEvent(PreTickEvent.class, event -> {
            GameObject occupant = incubatorSlot.getData().getOccupant();
            if (occupant instanceof AlienEgg) {
                hoverBox.setColor(Palette.RED_28);
            } else if (occupant instanceof Alien) {
                hoverBox.setColor(Palette.BLUE_28);
            } else {
                hoverBox.setColor(Palette.GREEN_28);
            }
        });

        UUID objectId = visualData.getId();
        slots.put(objectId, incubatorSlot);
        hoverBoxes.put(objectId, hoverBox);
        update(incubatorSlot, visualData);
        WorldContext.add(incubatorSlot, hoverBox);
    }

    @Override
    public void remove(IncubatorSlot visualObject) {
        UUID objectId = visualObject.getObjectId();
        IncubatorSlot incubatorSlot = slots.remove(objectId);
        HoverBox hoverBox = hoverBoxes.remove(objectId);
        if (Objects.equals(objectId, selectedSlotId)) {
            selectedSlotId = null;
            refreshHighlights();
        }
        WorldContext.remove(incubatorSlot, hoverBox);
    }

    @Override
    public void update(IncubatorSlot visualObject, IncubatorSlotData visualData) {
        visualObject.applyData(visualData);
        HoverBox hoverBox = hoverBoxes.get(visualData.getId());
        hoverBox.setPos(MessageUtils.from(visualData.getPos()).addY(0.01));
        refreshHighlights();
    }

    private boolean handleFactorySelection(UUID clickedId, IncubatorSlotData data) {
        if (!data.isFactorySlot() || data.getOccupant() == null) {
            return false;
        }

        if (selectedSlotId == null) {
            selectedSlotId = clickedId;
            refreshHighlights();
            return true;
        }

        if (Objects.equals(selectedSlotId, clickedId)) {
            selectedSlotId = null;
            refreshHighlights();
            return true;
        }

        IncubatorSlotData selectedData = slots.get(selectedSlotId).getData();
        Alien selectedAlien = alienOf(selectedData);
        Alien clickedAlien = alienOf(data);
        if (selectedAlien != null && clickedAlien != null
                && canMerge(selectedAlien, clickedAlien, selectedData.getMaxTier())) {
            MergeFactoryAliensPayload payload = new MergeFactoryAliensPayload(
                    selectedData.getSlotId(), data.getSlotId());
            MessageService.get().sendJson(AlienChannel.MERGE_FACTORY_ALIENS, payload);
            selectedSlotId = null;
            refreshHighlights();
            return true;
        }

        return true;
    }

    private static Alien alienOf(IncubatorSlotData data) {
        GameObject occupant = data.getOccupant();
        return occupant instanceof Alien ? (Alien) occupant : null;
    }

    private void refreshHighlights() {
        IncubatorSlotData selected = selectedSlotId == null ? null : slots.get(selectedSlotId).getData();
        Alien selectedAlien = selected == null ? null : alienOf(selected);
        int maxTier = selected == null ? 0 : selected.getMaxTier();

        for (Map.Entry<UUID, IncubatorSlot> entry : slots.entrySet()) {
            UUID slotId = entry.getKey();
            IncubatorSlot slot = entry.getValue();
            IncubatorSlotData data = slot.getData();

            if (selected == null || !data.isFactorySlot() || Objects.equals(slotId, selectedSlotId)) {
                slot.setTierHighlightColor(Palette.WHITE);
                continue;
            }

            Alien otherAlien = alienOf(data);
            if (otherAlien == null) {
                slot.setTierHighlightColor(Palette.WHITE);
                continue;
            }
            if (selectedAlien != null && canMerge(selectedAlien, otherAlien, maxTier)) {
                slot.setTierHighlightColor(Palette.GREEN);
            } else {
                slot.setTierHighlightColor(Palette.RED);
            }
        }
    }

}
