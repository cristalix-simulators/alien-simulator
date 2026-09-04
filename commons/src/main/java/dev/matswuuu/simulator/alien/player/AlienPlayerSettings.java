package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class AlienPlayerSettings extends SimulatorPlayerSettings {

    private boolean enableAutoSell = true;
    private boolean enableAutoMerge = true;

}
