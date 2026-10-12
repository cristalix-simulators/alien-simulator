package dev.matswuuu.simulator.alien.incubator.autogrower;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AutoGrowerClaimAlienPayload {

    private String worldId;
    private UUID alienId;

}
