package dev.matswuuu.simulator.alien.incubator;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ApplyEvolitePayload {

    private int slotId;
    private String evoliteName;
    private String evolutionName;

}