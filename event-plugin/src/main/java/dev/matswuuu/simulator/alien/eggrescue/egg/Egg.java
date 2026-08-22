package dev.matswuuu.simulator.alien.eggrescue.egg;

import dev.matswuuu.simulator.alien.eggrescue.config.EggDefinition;
import lombok.Data;
import org.bukkit.entity.ArmorStand;

import java.util.UUID;

@Data
public class Egg {

    private final long blockKey;
    private final UUID worldId;
    private EggDefinition definition;
    private long nextRespawn;
    private ArmorStand armorStand;

}
