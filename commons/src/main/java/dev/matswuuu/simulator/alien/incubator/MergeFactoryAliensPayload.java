package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class MergeFactoryAliensPayload {

    @SerializedName("firstSlotId")
    private int firstSlotId;
    @SerializedName("secondSlotId")
    private int secondSlotId;

}
