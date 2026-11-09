package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OpenSlotInfoMenuPayload {

    @SerializedName("slotDisplayName")
    private String slotDisplayName;
    @SerializedName("slotId")
    private int slotId;
    @SerializedName("discount")
    private double discount;

    @SerializedName("egg")
    private AlienEgg egg;
    @SerializedName("alien")
    private Alien alien;
    @SerializedName("maxEvolutions")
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
