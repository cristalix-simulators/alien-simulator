package dev.matswuuu.simulator.alien.player.persistence;

import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class AlienPlayerSettingsDocument extends PlayerSettingsDocument<AlienPlayerSettings> {

    private boolean enableAutoSell;

    @Override
    public PlayerSettingsDocument<AlienPlayerSettings> write(AlienPlayerSettings settings) {
        setEnableAutoSell(settings.isEnableAutoSell());
        return super.write(settings);
    }

    @Override
    public AlienPlayerSettings read(SimulatorPlayer simulatorPlayer) {
        AlienPlayerSettings settings = super.read(simulatorPlayer);
        settings.setEnableAutoSell(enableAutoSell);
        return settings;
    }

}
