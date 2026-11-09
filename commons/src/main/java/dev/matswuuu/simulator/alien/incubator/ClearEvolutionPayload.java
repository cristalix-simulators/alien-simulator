package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ClearEvolutionPayload {

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("evolutionName")
    private String evolutionName;

}