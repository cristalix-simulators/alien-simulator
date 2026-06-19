package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import lombok.Data;

import java.util.List;

@Data
public class AutoGrower {

    private String worldId;
    private List<GameEgg> inputEggs;
    private List<Alien> outputAliens;
    private boolean enabled;

}
