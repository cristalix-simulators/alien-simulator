package dev.matswuuu.simulator.alien.galacticboss;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;

public class GalacticBossConfigModule extends ArenaConfigModule {

    @Override
    public String getPath() {
        return "galacticBoss";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
    }

}
