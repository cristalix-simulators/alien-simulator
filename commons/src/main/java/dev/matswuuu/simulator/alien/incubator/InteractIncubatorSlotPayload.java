package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InteractIncubatorSlotPayload {

    @SerializedName("slotId")
    private int slotId;

}
