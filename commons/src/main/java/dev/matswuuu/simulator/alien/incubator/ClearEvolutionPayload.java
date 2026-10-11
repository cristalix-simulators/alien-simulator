package dev.matswuuu.simulator.alien.incubator;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ClearEvolutionPayload {

    private int slotId;
    private String evolutionName;

}