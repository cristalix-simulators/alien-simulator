package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Keyboard;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class IncubatorSlotManager implements VisualManager<IncubatorSlotData, IncubatorSlot> {

    private final Map<UUID, IncubatorSlot> slots = new HashMap<>();

    private IncubatorSlot getHoveredSlot() {
        return (IncubatorSlot) BoundingBoxUtil.getClosestVisibleElement(slots.values());
    }

    @Override
    public void init() {
        Enginex.registerEvent(GameTickPre.class, event -> {
            IncubatorSlot hoveredSlot = getHoveredSlot();
            for (IncubatorSlot slot : slots.values()) {
                slot.setPlayerHovered(slot == hoveredSlot);
            }
        });
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null) return;
            if (event.getState()) return;
            if (event.getButton() != 1) return;

            IncubatorSlot hoveredSlot = getHoveredSlot();
            if (hoveredSlot == null) return;

            IncubatorSlotData data = hoveredSlot.getData();
            InteractIncubatorSlotPayload payload = new InteractIncubatorSlotPayload(data.getSlotId());
            MessageService.get().sendJson(AlienChannel.INTERACT_INCUBATOR_SLOT, payload);
        });

        IncubatorSlotPlaceMenu placeMenu = new IncubatorSlotPlaceMenu();
        IncubatorEggInfoMenu eggInfoMenu = new IncubatorEggInfoMenu();
        IncubatorAlienInfoMenu alienInfoMenu = new IncubatorAlienInfoMenu();
        AutoGrowerMenu autoGrowerMenu = new AutoGrowerMenu();

        MessageService.registerListener(
                OpenSlotPlaceMenuPayload.class, AlienChannel.OPEN_INCUBATOR_SLOT_PLACE_MENU,
                payload -> {
                    String slotDisplayName = payload.getSlotDisplayName();
                    int slotId = payload.getSlotId();
                    placeMenu.open(slotDisplayName, slotId);
                }
        );
        MessageService.registerListener(
                OpenSlotInfoMenuPayload.class, AlienChannel.OPEN_INCUBATOR_SLOT_INFO_MENU,
                payload -> {
                    String slotDisplayName = payload.getSlotDisplayName();
                    int slotId = payload.getSlotId();
                    double discount = payload.getDiscount();
                    GameEgg egg =  payload.getEgg();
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
        update(incubatorSlot, visualData);

        slots.put(visualData.getId(), incubatorSlot);
        WorldContext.add(incubatorSlot);
    }

    @Override
    public void remove(IncubatorSlot visualObject) {
        IncubatorSlot incubatorSlot = slots.remove(visualObject.getObjectId());
        WorldContext.remove(incubatorSlot);
    }

    @Override
    public void update(IncubatorSlot visualObject, IncubatorSlotData visualData) {
        visualObject.applyData(visualData);
    }

}
