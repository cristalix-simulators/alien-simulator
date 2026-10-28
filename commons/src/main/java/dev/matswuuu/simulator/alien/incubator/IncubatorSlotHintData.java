package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.tutorial.hint.ElementHintData;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint on an incubator slot, selected by the client from the slots it has.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class IncubatorSlotHintData extends ElementHintData {

    public static final String TYPE = "incubator-slot";

    /**
     * Select a slot without an occupant.
     */
    private boolean empty;
    /**
     * Select a slot of this type.
     */
    private IncubatorSlotData.SlotType slotType;
    /**
     * Fall back to any slot (still respecting {@link #slotType}) if no slot matches.
     */
    private boolean anyIfNotFound;

}
