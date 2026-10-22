package dev.matswuuu.simulator.alien.incubator.autoincubator;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AutoIncubatorClaimAlienPayload {

    private int slotId;
    private UUID alienId;

}
