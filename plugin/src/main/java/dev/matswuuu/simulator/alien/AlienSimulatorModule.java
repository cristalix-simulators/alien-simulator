package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerFactory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.config.ConfigModule;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

public class AlienSimulatorModule extends SimulatorModule {

    public AlienSimulatorModule(Plugin plugin,
                                ObjectMapper objectMapper,
                                ConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    protected SimulatorPlayerFactory getPlayerFactory() {
        return new AlienSimulatorPlayerFactory();
    }

    @Override
    protected SimulatorPlayerInitializer<?> getPlayerInitializer() {
        return new AlienSimulatorPlayerInitializer(worldService);
    }

    @Override
    public void init() {
        super.init();
    }

}
