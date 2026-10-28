package dev.matswuuu.simulator.alien.incubator.hint;

import dev.matswuuu.simulator.alien.incubator.IncubatorSlotHintData;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint on an incubator slot. The slot is selected on the client, see {@link IncubatorSlotHintData}.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class IncubatorSlotHint extends Hint {

    public static final String TYPE = IncubatorSlotHintData.TYPE;

    private boolean empty;
    private IncubatorSlotData.SlotType slotType;
    private boolean anyIfNotFound;

}
