package dev.matswuuu.simulator.alien.eggrescue;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;

public class EggRescueConfigModule extends ArenaConfigModule {

    @Override
    public String getPath() {
        return "eggRescue";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
    }

}
