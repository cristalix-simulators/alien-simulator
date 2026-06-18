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
    private double discount;

    private GameEgg egg;
    private Alien alien;

    public OpenSlotInfoMenuPayload(String slotDisplayName, GameEgg egg) {
        this.slotDisplayName = slotDisplayName;
        this.egg = egg;
    }

    public OpenSlotInfoMenuPayload(String slotDisplayName, Alien alien) {
        this.slotDisplayName = slotDisplayName;
        this.alien = alien;
    }

}
