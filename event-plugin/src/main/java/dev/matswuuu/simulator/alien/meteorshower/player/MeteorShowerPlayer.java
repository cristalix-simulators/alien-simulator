package dev.matswuuu.simulator.alien.meteorshower.player;


import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.StatisticsKey;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class MeteorShowerPlayer extends EventPlayer {

    private OrePickaxe pickaxe;

    public MeteorShowerPlayer(UUID id) {
        super(id);
        registerStatistics(AlienStatisticsKey.ORE_MINED);
        registerStatistics(AlienStatisticsKey.DAMAGE_RECEIVED);
    }

}
