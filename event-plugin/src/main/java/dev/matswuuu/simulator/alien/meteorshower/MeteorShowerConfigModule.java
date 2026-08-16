package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;

import java.nio.file.Path;
import java.util.function.Predicate;

public class MeteorShowerConfigModule extends ArenaConfigModule {

    @Override
    public String getPath() {
        return "meteorShower";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
    }

}
