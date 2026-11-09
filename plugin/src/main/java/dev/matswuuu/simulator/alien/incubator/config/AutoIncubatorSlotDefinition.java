package dev.matswuuu.simulator.alien.incubator.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Properties of a single auto incubator slot. Definitions are listed per world and slot id in
 * {@link IncubatorConfig#getAutoIncubatorSlots()}; the position in the list is the slot index.
 */
@Data
public class AutoIncubatorSlotDefinition {

    /** Requirements a player has to complete to unlock the slot; an empty list leaves it always unlocked. */
    private List<@NotNull @Valid Requirement> requirements = Collections.emptyList();
    /** Maximum eggs the slot stores, including the one currently growing. */
    @Min(1)
    private int eggsLimit;
    /** Maximum hatched aliens the slot stores; growing pauses until the player claims them. */
    @Min(1)
    private int aliensLimit;

}
