package dev.matswuuu.simulator.alien.eggrescue;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import lombok.Getter;

@Getter
public class EggRescueConfigModule extends ArenaConfigModule {

    private ConfigSupplier<EntityConfig> entityConfig;

    @Override
    public String getPath() {
        return "eggRescue";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.entityConfig = service.registerConfig(EntityConfig.class, "simulator.event.eggRescue.entity");
    }

}
