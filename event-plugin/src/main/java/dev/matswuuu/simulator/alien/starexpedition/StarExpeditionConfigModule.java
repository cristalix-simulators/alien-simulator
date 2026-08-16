package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;

public class StarExpeditionConfigModule extends ArenaConfigModule {

    @Override
    public String getPath() {
        return "starExpedition";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
    }

}
