package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.world.IncubatorSlotModelData;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import lombok.val;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IncubatorSlotManager implements VisualManager<IncubatorSlotModelData, IncubatorSlot> {

    private final Map<UUID, IncubatorSlot> slots = new HashMap<>();

    @Override
    public void init() {
        Enginex.registerEvent(GameTickPre.class, event -> {
            IncubatorSlot hoveredSlot = (IncubatorSlot) BoundingBoxUtil.getClosestVisibleElement(slots.values());
            for (IncubatorSlot slot : slots.values()) {
                slot.setPlayerHovered(slot == hoveredSlot);
            }
        });
    }

    @Override
    public String getType() {
        return IncubatorSlotModelData.TYPE;
    }

    @Override
    public IncubatorSlot getVisualObject(UUID id) {
        return slots.get(id);
    }

    @Override
    public void add(IncubatorSlotModelData visualData) {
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
    public void update(IncubatorSlot visualObject, IncubatorSlotModelData visualData) {
        visualObject.applyData(visualData);
    }

}
