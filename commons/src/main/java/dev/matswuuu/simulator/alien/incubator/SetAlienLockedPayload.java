package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Sent by the client to lock or unlock the alien occupying a slot. A locked alien is never merged.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class SetAlienLockedPayload {

    @SerializedName("slotId")
    private int slotId;
    @SerializedName("locked")
    private boolean locked;

}
