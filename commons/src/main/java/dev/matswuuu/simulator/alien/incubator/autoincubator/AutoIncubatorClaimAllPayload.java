package dev.matswuuu.simulator.alien.incubator.autoincubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AutoIncubatorClaimAllPayload {

    @SerializedName("slotId")
    private int slotId;

}
