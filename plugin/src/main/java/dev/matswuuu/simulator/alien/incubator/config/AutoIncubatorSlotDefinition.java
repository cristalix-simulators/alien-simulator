package dev.matswuuu.simulator.alien.incubator.config;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * Properties of a single auto incubator slot. Definitions are listed per world and slot id in
 * {@link IncubatorConfig#getAutoIncubatorSlots()}; the position in the list is the slot index.
 */
@Data
public class AutoIncubatorSlotDefinition {

    @Min(0)
    private int requiredRebirth;
    /** Maximum eggs the slot stores, including the one currently growing. */
    @Min(1)
    private int eggsLimit;
    /** Maximum hatched aliens the slot stores; growing pauses until the player claims them. */
    @Min(1)
    private int aliensLimit;

}
