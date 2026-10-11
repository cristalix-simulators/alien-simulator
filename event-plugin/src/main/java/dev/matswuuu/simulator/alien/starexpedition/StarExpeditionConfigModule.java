package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.starexpedition.config.StarExpeditionConfig;
import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

@Getter
public class StarExpeditionConfigModule extends ArenaConfigModule {

    private ConfigSupplier<StarExpeditionConfig> starExpeditionConfig;
    private ConfigSupplier<EntityConfig> entityConfig;
    private ConfigSupplier<TowerConfig> towerConfig;

    @Override
    public String getPath() {
        return "starExpedition";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.starExpeditionConfig = service.registerConfig(
                StarExpeditionConfig.class, "simulator.event.starExpedition");
        this.entityConfig = service.registerConfig(
                EntityConfig.class, "simulator.event.starExpedition.entity");
        this.towerConfig = service.registerConfig(
                TowerConfig.class, "simulator.event.starExpedition.tower");
    }

}
