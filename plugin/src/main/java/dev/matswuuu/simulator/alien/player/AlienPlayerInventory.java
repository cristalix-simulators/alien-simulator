package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

public class AlienPlayerInventory extends SimulatorPlayerInventory {

    @Override
    public String getSection(GameObject gameObject) {
        return switch (gameObject) {
            case Alien _ -> "alien";
            default -> super.getSection(gameObject);
        };
    }

}
