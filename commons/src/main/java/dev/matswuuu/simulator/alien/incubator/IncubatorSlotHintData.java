package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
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
    @SerializedName("empty")
    private boolean empty;
    /**
     * Select a slot of this type.
     */
    @SerializedName("slotType")
    private IncubatorSlotData.SlotType slotType;
    /**
     * Fall back to any slot (still respecting {@link #slotType}) if no slot matches.
     */
    @SerializedName("anyIfNotFound")
    private boolean anyIfNotFound;

}
