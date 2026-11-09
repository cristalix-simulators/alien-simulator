package dev.matswuuu.simulator.alien.incubator.autoincubator;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Sent by the client to move eggs in or out of the slot, and by the server to report the slot state.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class UpdateAutoIncubatorPayload {

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("addInputEggs")
    private List<UUID> addInputEggs = Collections.emptyList();
    @SerializedName("removeInputEggs")
    private List<UUID> removeInputEggs = Collections.emptyList();
    @SerializedName("growingEgg")
    private AlienEgg growingEgg;

    public UpdateAutoIncubatorPayload(int slotId,
                                      List<UUID> addInputEggs,
                                      List<UUID> removeInputEggs) {
        this.slotId = slotId;
        this.addInputEggs = addInputEggs;
        this.removeInputEggs = removeInputEggs;
    }

    public UpdateAutoIncubatorPayload(int slotId, AlienEgg growingEgg) {
        this.slotId = slotId;
        this.growingEgg = growingEgg;
    }

}
