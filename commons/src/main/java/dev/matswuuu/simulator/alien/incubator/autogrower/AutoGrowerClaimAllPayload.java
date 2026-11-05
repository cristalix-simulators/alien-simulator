package dev.matswuuu.simulator.alien.incubator.autogrower;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AutoGrowerClaimAllPayload {

    @SerializedName("worldId")
    private String worldId;

}
