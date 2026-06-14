package dev.matswuuu.simulator.alien.visual.incubator;

import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.visual.VisualManager;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IncubatorSlotManager implements VisualManager<IncubatorSlotData, IncubatorSlot> {

    private final Map<UUID, IncubatorSlot> slots = new HashMap<>();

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
