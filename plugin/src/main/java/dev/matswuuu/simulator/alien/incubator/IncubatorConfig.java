package dev.matswuuu.simulator.alien.incubator;

import lombok.Data;

import java.util.Set;

@Data
public class IncubatorConfig {

    private Set<IncubatorSlotDefinition> slots;

}
