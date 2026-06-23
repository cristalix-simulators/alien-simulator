package dev.matswuuu.simulator.alien.game;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.config.PlayerConfig;
import dev.matswuuu.simulator.game.GameObject;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.HashMap;
import java.util.UUID;

@Slf4j
public class PlayerService {

    private final ConfigSupplier<PlayerConfig> playerConfig;

    public PlayerService(ConfigSupplier<PlayerConfig> playerConfig) {
        this.playerConfig = playerConfig;
    }

    public void initializeInventory(AlienPlayerInventory playerInventory) {
        PlayerConfig config = playerConfig.get();
        playerInventory.setLimits(new HashMap<>(config.getInventoryBaseLimits()));
        playerInventory.setDefaultItemLimit(config.getDefaultItemLimit());
    }

    public boolean addItem(AlienSimulatorPlayer simulatorPlayer, GameObject item) {
        AlienPlayerInventory inventory = simulatorPlayer.getInventory();
        if (inventory.addItem(item) == AlienPlayerInventory.AddResult.LIMIT_REACHED) {
            return false;
            // TODO: Send error message
        }

        return true;
    }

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
