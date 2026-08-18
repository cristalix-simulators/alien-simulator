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
    private double x;
    private double y;
    private double z;
    private double dirX;
    private double dirY;
    private double dirZ;
    private double range;
    private double projectileSpeed;

}