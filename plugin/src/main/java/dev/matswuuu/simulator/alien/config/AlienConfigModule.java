package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.ConfigModule;
import tools.jackson.databind.ObjectMapper;

public class AlienConfigModule extends ConfigModule {

    public AlienConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
    }

}
