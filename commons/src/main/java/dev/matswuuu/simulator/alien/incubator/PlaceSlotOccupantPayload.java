package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class PlaceSlotOccupantPayload {

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("objectId")
    private UUID objectId;

}
