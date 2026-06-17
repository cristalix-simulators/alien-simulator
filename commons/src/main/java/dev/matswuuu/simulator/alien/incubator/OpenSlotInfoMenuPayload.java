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

    private String worldName;
    private int slotIndex;

    private GameEgg egg;
    private Alien alien;

    public OpenSlotInfoMenuPayload(String worldName, int slotIndex, GameEgg egg) {
        this.worldName = worldName;
        this.slotIndex = slotIndex;
        this.egg = egg;
    }

    public OpenSlotInfoMenuPayload(String worldName, int slotIndex, Alien alien) {
        this.worldName = worldName;
        this.slotIndex = slotIndex;
        this.alien = alien;
    }

}
