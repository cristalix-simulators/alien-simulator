package dev.matswuuu.simulator.alien.eggrescue.player;

import dev.matswuuu.simulator.alien.eggrescue.egg.Egg;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.event.player.EventPlayer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class EggRescuePlayer extends EventPlayer {

    private Egg currentEgg;

    public EggRescuePlayer(UUID id) {
        super(id);
        registerStatistics(AlienStatisticsKey.EGG_RESCUED);
        registerStatistics(AlienStatisticsKey.DAMAGE_RECEIVED);
    }

    public boolean hasEgg() {
        return currentEgg != null;
    }

}
