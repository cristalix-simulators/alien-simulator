package dev.matswuuu.simulator.alien.incubator;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class MergeFactoryAliensPayload {

    private int firstSlotId;
    private int secondSlotId;

}
