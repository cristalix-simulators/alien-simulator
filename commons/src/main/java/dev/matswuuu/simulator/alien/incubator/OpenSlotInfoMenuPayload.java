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

    public OpenSlotInfoMenuPayload(String slotDisplayName,
                                   int slotId,
                                   double discount,
                                   GameEgg egg) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
        this.discount = discount;
        this.egg = egg;
    }

    public OpenSlotInfoMenuPayload(String slotDisplayName,
                                   int slotId,
                                   double discount,
                                   Alien alien) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
        this.discount = discount;
        this.alien = alien;
    }

}
