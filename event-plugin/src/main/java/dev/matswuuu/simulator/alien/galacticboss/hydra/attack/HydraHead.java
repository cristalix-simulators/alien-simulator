package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraEntity;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import org.bukkit.Location;

public enum HydraHead {

    LEFT,
    MID,
    RIGHT;

    public Location location(HydraEntity hydra, HydraConfig config) {
        return switch (this) {
            case LEFT -> hydra.getHeadLocation(config.getLeftHeadOffset());
            case MID -> hydra.getHeadLocation(config.getMidHeadOffset());
            case RIGHT -> hydra.getHeadLocation(config.getRightHeadOffset());
        };
    }

}
