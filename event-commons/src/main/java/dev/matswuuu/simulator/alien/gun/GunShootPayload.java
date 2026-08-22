package dev.matswuuu.simulator.alien.gun;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GunShootPayload {

    public static final String CHANNEL = "sim:gun-shoot";

    private UUID shooterId;
    private String gunId;
    private double[] pos;
    private double[] dir;
    private double range;
    private double projectileSpeed;
    /**
     * Distance from the shooter's eye along {@code dir} where the server-side hitscan
     * hit an entity, or {@code -1} if nothing was hit.
     */
    private double hitDistance = -1;

}