package dev.matswuuu.simulator.alien.starexpedition.player;

import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.player.StatisticsKey;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class StarExpeditionPlayer extends EventPlayer {

    public StarExpeditionPlayer(UUID id) {
        super(id);
        registerStatistics(AlienStatisticsKey.KILLED_ALIENS);
        registerStatistics(AlienStatisticsKey.KILLED_PLAYERS);
        registerStatistics(AlienStatisticsKey.DAMAGE_DEALT);
        registerStatistics(AlienStatisticsKey.DAMAGE_RECEIVED);
    }

}
