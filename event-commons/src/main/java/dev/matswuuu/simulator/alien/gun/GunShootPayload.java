package dev.matswuuu.simulator.alien.gun;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GunShootPayload {

    public static final String CHANNEL = "sim:gun-shoot";

    @SerializedName("shooterId")
    private UUID shooterId;
    @SerializedName("gunId")
    private String gunId;
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("dir")
    private double[] dir;
    @SerializedName("range")
    private double range;
    @SerializedName("projectileSpeed")
    private double projectileSpeed;
    /**
     * Distance from the shooter's eye along {@code dir} where the server-side hitscan
     * hit an entity, or {@code -1} if nothing was hit.
     */
    @SerializedName("hitDistance")
    private double hitDistance = -1;

}