package dev.matswuuu.simulator.alien.incubator.autogrower;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AutoGrowerClaimAlienPayload {

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("alienId")
    private UUID alienId;

}
