package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.UUID;

@Slf4j
public class AlienService {

    public void deleteAliens(AlienSimulatorPlayer simulatorPlayer,
                             Collection<UUID> alienIds) {
        simulatorPlayer.getAliens().removeIf(alien -> alienIds.contains(alien.getId()));
        log.info("Deleted aliens. playerId={}, alienIds={}", simulatorPlayer.getId(), alienIds);
    }

}
