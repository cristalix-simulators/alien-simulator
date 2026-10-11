package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.meteorshower.ore.config.OreConfig;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import lombok.Getter;

@Getter
public class MeteorShowerConfigModule extends ArenaConfigModule {

    private ConfigSupplier<dev.matswuuu.simulator.alien.mine.config.OreConfig> oreConfig;
    private ConfigSupplier<OreConfig> eventOreConfig;
    private ConfigSupplier<EntityConfig> entityConfig;

    @Override
    public String getPath() {
        return "meteorShower";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);

        this.oreConfig = service.registerConfig(dev.matswuuu.simulator.alien.mine.config.OreConfig.class, "simulator.ore");

        this.eventOreConfig = service.registerConfig(OreConfig.class, "simulator.event.meteorShower.ore");
        this.entityConfig = service.registerConfig(EntityConfig.class, "simulator.event.meteorShower.entity");
    }

}
