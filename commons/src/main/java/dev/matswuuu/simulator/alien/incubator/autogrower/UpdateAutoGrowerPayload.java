package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.alien.egg.GameEgg;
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

    private String worldId;
    private List<UUID> addInputsEggs = Collections.emptyList();
    private List<UUID> removeInputEggs = Collections.emptyList();
    private boolean enabled;
    private int incubatorSlots;
    private int growingEggs;
    private int aliensDone;

    public UpdateAutoGrowerPayload(String worldId,
                                   List<UUID> addInputsEggs,
                                   List<UUID> removeInputEggs,
                                   boolean enabled) {
        this.worldId = worldId;
        this.addInputsEggs = addInputsEggs;
        this.removeInputEggs = removeInputEggs;
        this.enabled = enabled;
    }

    public UpdateAutoGrowerPayload(String worldId,
                                   boolean enabled,
                                   int incubatorSlots,
                                   int growingEggs,
                                   int aliensDone) {
        this.worldId = worldId;
        this.enabled = enabled;
        this.incubatorSlots = incubatorSlots;
        this.growingEggs = growingEggs;
        this.aliensDone = aliensDone;
    }

}
