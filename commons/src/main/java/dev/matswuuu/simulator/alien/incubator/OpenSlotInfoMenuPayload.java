package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OpenSlotInfoMenuPayload {

    private String slotDisplayName;
    private int slotId;
    private double discount;

    private GameEgg egg;
    private Alien alien;

    public OpenSlotInfoMenuPayload(String slotDisplayName, int slotId, GameEgg egg) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
        this.egg = egg;
    }

    public OpenSlotInfoMenuPayload(String slotDisplayName, int slotId, Alien alien) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
        this.alien = alien;
    }

}
