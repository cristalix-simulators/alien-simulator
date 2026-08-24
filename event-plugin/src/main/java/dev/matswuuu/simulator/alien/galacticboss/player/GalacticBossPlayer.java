package dev.matswuuu.simulator.alien.galacticboss.player;

import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.StatisticsKey;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class GalacticBossPlayer extends EventPlayer {

    public GalacticBossPlayer(UUID id) {
        super(id);
        registerStatistics(AlienStatisticsKey.KILLED_PLAYERS);
        registerStatistics(AlienStatisticsKey.DAMAGE_DEALT);
        registerStatistics(AlienStatisticsKey.DAMAGE_RECEIVED);
    }

}
