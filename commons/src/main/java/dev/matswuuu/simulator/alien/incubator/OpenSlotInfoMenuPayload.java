package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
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

    private AlienEgg egg;
    private Alien alien;
    private int maxEvolutions;

    public OpenSlotInfoMenuPayload(String slotDisplayName,
                                   int slotId,
                                   double discount,
                                   AlienEgg egg) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
        this.discount = discount;
        this.egg = egg;
    }

    public OpenSlotInfoMenuPayload(String slotDisplayName,
                                   int slotId,
                                   double discount,
                                   Alien alien,
                                   int maxEvolutions) {
        this.slotDisplayName = slotDisplayName;
        this.slotId = slotId;
        this.discount = discount;
        this.alien = alien;
        this.maxEvolutions = maxEvolutions;
    }

}
