package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenu;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenuPayload;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.*;

public class IncubatorSlotManager implements VisualManager<IncubatorSlotData, IncubatorSlot> {

    private final Map<UUID, IncubatorSlot> slots = new HashMap<>();
    private final HoverInfo hoverInfo = new HoverInfo();

    private UUID selectedSlotId;

    private static boolean canMerge(Alien first, Alien second, int maxTier) {
        return first.getTier() + 1 <= maxTier && first.canMerge(second);
    }

    private IncubatorSlot getHoverSlot() {
        return (IncubatorSlot) BoundingBoxUtil.getClosestVisibleElement(slots.values());
    }

    @Override
    public void init() {
        Enginex.registerEvent(GameTickPre.class, event -> {
            HudService hudService = SimulatorMod.get().getBean(HudService.class);
            TopHud topHud = hudService.getTopHud();

            IncubatorSlot hoveredSlot = getHoverSlot();
            if (hoveredSlot == null) {
                hoverInfo.setEnabled(false);
                topHud.setEnabled(true);
            } else {
                IncubatorSlotData data = hoveredSlot.getData();
                GameObject occupant = data.getOccupant();
                Text slotText = new Text(data.getDisplayName())
                        .setFont(Font.MINECRAFT_FIVE)
                        .setOriginAndAlign(Relative.CENTER);
                Text footerText = new Text("\uE3FF §7Открыть")
                        .setOriginAndAlign(Relative.CENTER);

                if (occupant == null) {
                    hoverInfo.setElements(slotText, footerText);
                } else {
                    HasRarity hasRarity = (HasRarity) occupant;
                    String textColor = hasRarity.getRarity().getTextColor();

                    Text occupantText = new Text(textColor + occupant.getDisplayName())
                            .setFont(Font.MINECRAFT_FIVE)
                            .setScale(1.24)
                            .setOriginAndAlign(Relative.CENTER);
                    hoverInfo.setElements(slotText, occupantText, footerText);
                }

                hoverInfo.setEnabled(true);
                topHud.setEnabled(false);
            }
        });
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;

            IncubatorSlot slot = getHoverSlot();
            if (slot == null) return;

            IncubatorSlotData data = slot.getData();

            if (event.getButton() == 0) {
                handleFactorySelection(data.getId(), data);
            } else if (event.getButton() == 1) {
                InteractIncubatorSlotPayload payload = new InteractIncubatorSlotPayload(data.getSlotId());
                MessageService.get().sendJson(AlienChannel.INTERACT_INCUBATOR_SLOT, payload);
            }
        });

        IncubatorSlotPlaceMenu placeMenu = new IncubatorSlotPlaceMenu();
        IncubatorEggInfoMenu eggInfoMenu = new IncubatorEggInfoMenu();
        IncubatorAlienInfoMenu alienInfoMenu = new IncubatorAlienInfoMenu();
        AutoGrowerMenu autoGrowerMenu = new AutoGrowerMenu();
        ControlPanelMenu controlPanelMenu = new ControlPanelMenu();

        MessageService.registerListener(
                OpenSlotPlaceMenuPayload.class, AlienChannel.OPEN_SLOT_PLACE_MENU,
                payload -> {
                    Set<String> categories = payload.getCategories();
                    String slotDisplayName = payload.getSlotDisplayName();
                    int slotId = payload.getSlotId();
                    placeMenu.open(categories, slotDisplayName, slotId);
                }
        );
        MessageService.registerListener(
                OpenSlotInfoMenuPayload.class, AlienChannel.OPEN_SLOT_INFO_MENU,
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
                ControlPanelMenuPayload.class, ControlPanelMenuPayload.OPEN_CONTROL_PANEL_MENU,
                payload -> {
                    controlPanelMenu.setWorlds(payload.getWorlds());
                    controlPanelMenu.open();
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

        Overlay.add(hoverInfo);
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

        UUID objectId = visualData.getId();
        slots.put(objectId, incubatorSlot);
        update(incubatorSlot, visualData);
        WorldContext.add(incubatorSlot);
    }

    @Override
    public void remove(IncubatorSlot visualObject) {
        UUID objectId = visualObject.getObjectId();
        IncubatorSlot incubatorSlot = slots.remove(objectId);
        if (Objects.equals(objectId, selectedSlotId)) {
            selectedSlotId = null;
            refreshHighlights();
        }
        WorldContext.remove(incubatorSlot);
    }

    @Override
    public void update(IncubatorSlot visualObject, IncubatorSlotData visualData) {
        IncubatorSlotData oldData = visualObject.getData();

        // In case when alien was selected and removed
        if (Objects.equals(oldData.getId(), selectedSlotId)
                && !Objects.equals(oldData.getOccupant(), visualData.getOccupant())) {
            selectedSlotId = null;
        }

        visualObject.applyData(visualData);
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

            if (selected != null && Objects.equals(slotId, selectedSlotId)) {
                slot.setTierHighlightColor(Palette.BLUE);
                continue;
            }

            if (selected == null || !data.isFactorySlot()) {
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
