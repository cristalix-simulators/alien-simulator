package dev.matswuuu.simulator.alien.eggrescue.egg;

import dev.matswuuu.simulator.alien.eggrescue.egg.config.EggDefinition;
import lombok.Data;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;

@Data
public class Egg {

    private final Location location;

    private EggDefinition definition;
    private long nextRespawn;
    private ArmorStand armorStand;
    private boolean placed;


}
