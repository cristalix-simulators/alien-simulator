package dev.matswuuu.simulator.alien.incubator.config;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;
import java.util.Set;

@Data
public class IncubatorConfig {

    @NotEmpty
    private Map<String, Map<String, Integer>> initialSlots;
    @NotEmpty
    private Map<String, Map<String, Integer>> factorySlots;
    @NotEmpty
    private Set<SlotDefinition> slots;

    public boolean isFactorySlot(String slotId) {
        return factorySlots.values().stream()
                .flatMap(m -> m.keySet().stream())
                .anyMatch(id -> id.equals(slotId));
    }

}
