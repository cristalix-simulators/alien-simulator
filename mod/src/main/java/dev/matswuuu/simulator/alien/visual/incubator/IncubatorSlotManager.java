package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.alien.incubator.autoincubator.OpenAutoIncubatorMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autoincubator.UpdateAutoIncubatorPayload;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenu;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenuPayload;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.world.ZoneIntersectionService;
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
import gg.cristalix.enginex.render.context.type.WorldPostContext;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;

import java.time.Duration;
import java.util.*;

public class IncubatorSlotManager implements VisualManager<IncubatorSlotData, IncubatorSlot> {

    // Sentinel: keep the previously applied info text unchanged for this tick
    private static final String NO_UPDATE = "";

    @Getter
    private final Map<UUID, IncubatorSlot> slots = new HashMap<>();
    private final HoverInfo hoverInfo = new HoverInfo();

    private IncubatorSlot selectedSlot;
    private String lastMergeInfoText;

    private static boolean canMerge(Alien first, Alien second, int maxTier) {
        return first != null
                && second != null
                && first.getTier() + 1 <= maxTier
                && first.canMerge(second);
    }

    private IncubatorSlot getHoverSlot() {
        return (IncubatorSlot) BoundingBoxUtil.getClosestVisibleElement(slots.values());
    }

    @Override
    public void init() {
        Enginex.registerEvent(GameTickPre.class, event -> {
            HudService hudService = SimulatorMod.get().getBean(HudService.class);
            ZoneIntersectionService zoneService = SimulatorMod.get().getBean(ZoneIntersectionService.class);
            MainHud mainHud = hudService.getMainHud();
            TopHud topHud = hudService.getTopHud();

            boolean inMergeZone = zoneService.getInsideZones().stream()
                    .anyMatch(zone -> zone.startsWith("merge-zone"));

            IncubatorSlot hoveredSlot = getHoverSlot();

            // Desired info bar text for this tick: null = hide, NO_UPDATE = keep previous
            String mergeInfoText = NO_UPDATE;
            if (hoveredSlot == null) {
                hoverInfo.setEnabled(false);
                topHud.setEnabled(true);

                if (!inMergeZone) {
                    mergeInfoText = null;
                } else if (selectedSlot != null) {
                    mergeInfoText = AlienI18n.INCUBATOR_MERGE_WITH_SELECTED;
                } else {
                    mergeInfoText = AlienI18n.INCUBATOR_SELECT_SLOT;
                }
            } else {
                IncubatorSlotData hoveredData = hoveredSlot.getData();
                GameObject occupant = hoveredData.getOccupant();
                Text slotText = new Text(hoveredData.getDisplayName())
                        .setFont(Font.MINECRAFT_FIVE)
                        .setOriginAndAlign(Relative.CENTER);
                Text footerText = new Text(SimulatorI18n.of(AlienI18n.INCUBATOR_OPEN))
                        .setOriginAndAlign(Relative.CENTER);

                if (occupant == null) {
                    hoverInfo.setElements(slotText, footerText);
                } else {
                    HasRarity hasRarity = (HasRarity) occupant;
                    String textColor = hasRarity.getRarity().getTextColor();

                    Text occupantText = new Text(textColor + TextUtil.getLocalizedText(occupant.getDisplayName()))
                            .setFont(Font.MINECRAFT_FIVE)
                            .setScale(1.24)
                            .setOriginAndAlign(Relative.CENTER);
                    hoverInfo.setElements(slotText, occupantText, footerText);
                }

                if (selectedSlot != null) {
                    Alien selectedAlien = alienOf(selectedSlot.getData());
                    Alien hoveredAlien = alienOf(hoveredData);
                    if (!inMergeZone) {
                        mergeInfoText = null;
                    } else if (selectedSlot == hoveredSlot || hoveredAlien == null) {
                        mergeInfoText = AlienI18n.INCUBATOR_MERGE_WITH_SELECTED;
                    } else if (canMerge(selectedAlien, hoveredAlien, hoveredData.getMaxTier())) {
                        mergeInfoText = AlienI18n.INCUBATOR_MERGE_THIS;
                    } else {
                        mergeInfoText = AlienI18n.INCUBATOR_CANNOT_MERGE;
                    }
                }

                hoverInfo.setEnabled(true);
                topHud.setEnabled(false);
            }

            if (!Objects.equals(mergeInfoText, NO_UPDATE) && !Objects.equals(mergeInfoText, lastMergeInfoText)) {
                lastMergeInfoText = mergeInfoText;
                if (mergeInfoText == null) {
                    mainHud.removeInfo("merge");
                } else {
                    mainHud.setInfo("merge", null, mergeInfoText, Duration.ZERO);
                }
            }
        });
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;

            IncubatorSlot slot = getHoverSlot();
            if (slot == null) return;


            if (event.getButton() == 0) {
                handleFactorySelection(slot);
            } else if (event.getButton() == 1) {
                IncubatorSlotData data = slot.getData();
                InteractIncubatorSlotPayload payload = new InteractIncubatorSlotPayload(data.getSlotId());
                MessageService.get().sendJson(AlienChannel.INTERACT_INCUBATOR_SLOT, payload);
            }
        });

        IncubatorSlotPlaceMenu placeMenu = new IncubatorSlotPlaceMenu();
        IncubatorEggInfoMenu eggInfoMenu = new IncubatorEggInfoMenu();
        IncubatorAlienInfoMenu alienInfoMenu = new IncubatorAlienInfoMenu();
        AutoGrowerMenu autoGrowerMenu = new AutoGrowerMenu();
        AutoIncubatorSlotMenu autoIncubatorSlotMenu = new AutoIncubatorSlotMenu();
        ControlPanelMenu controlPanelMenu = new ControlPanelMenu();

        MessageService.registerListener(
                OpenSlotPlaceMenuPayload.class, AlienChannel.OPEN_SLOT_PLACE_MENU,
                payload -> {
                    Set<String> categories = payload.getCategories();
                    String slotDisplayName = payload.getSlotDisplayName();
                    String worldId = payload.getWorldId();
                    int slotId = payload.getSlotId();
                    placeMenu.open(categories, slotDisplayName, worldId, slotId);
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
                        alienInfoMenu.setAlien(slotDisplayName, slotId, alien, payload.getMaxEvolutions());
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
                OpenAutoIncubatorMenuPayload.class, AlienChannel.OPEN_AUTO_INCUBATOR_MENU,
                autoIncubatorSlotMenu::open
        );
        MessageService.registerListener(
                UpdateAutoIncubatorPayload.class, AlienChannel.UPDATE_AUTO_INCUBATOR,
                payload -> {
                    if (autoIncubatorSlotMenu.getSlotId() != payload.getSlotId()) {
                        return;
                    }

                    autoIncubatorSlotMenu.update(payload);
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
        IncubatorSlot incubatorSlot = slots.remove(visualObject.getObjectId());
        if (visualObject == selectedSlot) {
            selectedSlot = null;
            refreshHighlights();
        }
        WorldContext.remove(incubatorSlot);
    }

    @Override
    public void update(IncubatorSlot visualObject, IncubatorSlotData visualData) {
        IncubatorSlotData oldData = visualObject.getData();

        // In case when alien was selected and removed
        if (visualObject == selectedSlot
                && !Objects.equals(oldData.getOccupant(), visualData.getOccupant())) {
            selectedSlot = null;
        }

        visualObject.applyData(visualData);
        refreshHighlights();
    }

    private void handleFactorySelection(IncubatorSlot slot) {
        IncubatorSlotData data = slot.getData();
        if (!data.isFactorySlot() || data.getOccupant() == null) {
            return;
        }

        if (selectedSlot == null) {
            selectedSlot = slot;
            refreshHighlights();
            return;
        }

        if (Objects.equals(selectedSlot, slot)) {
            selectedSlot = null;
            refreshHighlights();
            return;
        }

        IncubatorSlotData selectedData = selectedSlot.getData();
        Alien selectedAlien = alienOf(selectedData);
        Alien clickedAlien = alienOf(data);
        if (canMerge(selectedAlien, clickedAlien, selectedData.getMaxTier())) {
            MergeFactoryAliensPayload payload = new MergeFactoryAliensPayload(
                    selectedData.getSlotId(), data.getSlotId());
            MessageService.get().sendJson(AlienChannel.MERGE_FACTORY_ALIENS, payload);
            selectedSlot = null;
            refreshHighlights();
        }
    }

    private static Alien alienOf(IncubatorSlotData data) {
        GameObject occupant = data.getOccupant();
        return occupant instanceof Alien ? (Alien) occupant : null;
    }

    private void refreshHighlights() {
        IncubatorSlotData selectedData = selectedSlot == null ? null : selectedSlot.getData();
        Alien selectedAlien = selectedData == null ? null : alienOf(selectedData);

        for (Map.Entry<UUID, IncubatorSlot> entry : slots.entrySet()) {
            IncubatorSlot slot = entry.getValue();
            IncubatorSlotData data = slot.getData();

            if (selectedData != null && slot == selectedSlot) {
                slot.setTierHighlightColor(Palette.BLUE);
                continue;
            }

            if (selectedData == null || !data.isFactorySlot()) {
                slot.setTierHighlightColor(Palette.WHITE);
                continue;
            }

            Alien otherAlien = alienOf(data);
            if (otherAlien == null) {
                slot.setTierHighlightColor(Palette.WHITE);
            } else if (canMerge(selectedAlien, otherAlien, data.getMaxTier())) {
                slot.setTierHighlightColor(Palette.GREEN);
            } else {
                slot.setTierHighlightColor(Palette.RED);
            }
        }
    }

    public Optional<IncubatorSlot> getSlot(boolean empty,
                                           boolean factory,
                                           boolean anyIfNotFound) {
        Optional<IncubatorSlot> result = slots.values().stream()
                .filter(slot -> !empty || slot.getData().getOccupant() != null)
                .filter(slot -> !factory || slot.getData().isFactorySlot())
                .findFirst();
        if (result.isPresent() || !anyIfNotFound) {
            return result;
        }

        return slots.values().stream()
                .filter(slot -> !factory || slot.getData().isFactorySlot())
                .findFirst();
    }

}
