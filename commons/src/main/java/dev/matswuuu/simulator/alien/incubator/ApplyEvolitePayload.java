package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ApplyEvolitePayload {

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("evoliteName")
    private String evoliteName;
    @SerializedName("evolutionName")
    private String evolutionName;

}