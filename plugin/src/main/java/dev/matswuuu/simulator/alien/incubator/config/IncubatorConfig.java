package dev.matswuuu.simulator.alien.incubator.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Data
public class IncubatorConfig {

    @NotEmpty
    private Map<String, Map<String, Integer>> initialSlots;
    @NotEmpty
    private Set<IncubatorSlotDefinition> slots;

}
