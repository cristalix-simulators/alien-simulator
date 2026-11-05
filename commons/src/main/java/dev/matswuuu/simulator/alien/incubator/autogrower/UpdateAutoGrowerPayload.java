package dev.matswuuu.simulator.alien.incubator.autogrower;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UpdateAutoGrowerPayload {

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("addInputsEggs")
    private List<UUID> addInputsEggs = Collections.emptyList();
    @SerializedName("removeInputEggs")
    private List<UUID> removeInputEggs = Collections.emptyList();
    @SerializedName("enabled")
    private boolean enabled;
    @SerializedName("autoMerge")
    private boolean autoMerge;
    @SerializedName("incubatorSlots")
    private int incubatorSlots;
    @SerializedName("growingEggs")
    private int growingEggs;
    @SerializedName("aliensDone")
    private int aliensDone;

    public UpdateAutoGrowerPayload(String worldId,
                                   List<UUID> addInputsEggs,
                                   List<UUID> removeInputEggs,
                                   boolean enabled,
                                   boolean autoMerge) {
        this.worldId = worldId;
        this.addInputsEggs = addInputsEggs;
        this.removeInputEggs = removeInputEggs;
        this.enabled = enabled;
        this.autoMerge = autoMerge;
    }

    public UpdateAutoGrowerPayload(String worldId,
                                   boolean enabled,
                                   boolean autoMerge,
                                   int incubatorSlots,
                                   int growingEggs,
                                   int aliensDone) {
        this.worldId = worldId;
        this.enabled = enabled;
        this.autoMerge = autoMerge;
        this.incubatorSlots = incubatorSlots;
        this.growingEggs = growingEggs;
        this.aliensDone = aliensDone;
    }

}
