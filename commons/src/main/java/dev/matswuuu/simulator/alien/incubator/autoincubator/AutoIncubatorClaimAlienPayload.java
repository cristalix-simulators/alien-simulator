package dev.matswuuu.simulator.alien.incubator.autoincubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AutoIncubatorClaimAlienPayload {

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("alienId")
    private UUID alienId;

}
