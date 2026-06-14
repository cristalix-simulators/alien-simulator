package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

public class IncubatorService {

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;

    public IncubatorService(VisualObjectService visualObjectService,
                            SimulatorWorldService worldService,
                            ConfigSupplier<IncubatorConfig> incubatorSlotConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
//        init(incubatorSlotConfig.get());
    }

    private void init(IncubatorConfig incubatorConfig) {
        for (IncubatorSlotDefinition slot : incubatorConfig.getSlots()) {
            Location location = worldService.getStartingWorld()
                    .getMap()
                    .requirePoint(IncubatorSlotDefinition.SPAWN_LABEL, slot.getId())
                    .getLocation();
            addIncubator(slot, location);
        }
    }

    public void addIncubator(IncubatorSlotDefinition incubator, Location location) {
        IncubatorSlot incubatorSlot = new IncubatorSlot(location);
        incubatorSlot.setLocationAndRotation(location);
        incubatorSlot.setModelDisplay(incubator.getModelDisplay());
        visualObjectService.addVisualObjects(incubatorSlot);
    }

}
