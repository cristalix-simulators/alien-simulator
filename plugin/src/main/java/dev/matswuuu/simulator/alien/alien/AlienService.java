package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.UUID;

@Slf4j
public class AlienService {

    public boolean addAlien(AlienSimulatorPlayer simulatorPlayer, Alien alien) {
        AlienPlayerInventory inventory = simulatorPlayer.getInventory();
        if (inventory.addAlien(alien) == AlienPlayerInventory.AddResult.LIMIT_REACHED) {
            return false;
            // TODO: Send error message
        }

        return true;
    }

    public void deleteAliens(AlienSimulatorPlayer simulatorPlayer,
                             Collection<UUID> alienIds) {
        simulatorPlayer.getInventory().getAliens().removeIf(alien -> alienIds.contains(alien.getId()));
        log.info("Deleted aliens. playerId={}, alienIds={}", simulatorPlayer.getId(), alienIds);
    }

}
