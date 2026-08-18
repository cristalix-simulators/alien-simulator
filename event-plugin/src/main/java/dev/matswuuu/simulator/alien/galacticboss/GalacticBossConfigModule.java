package dev.matswuuu.simulator.alien.galacticboss;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.game.gun.config.GunConfig;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import lombok.Getter;

@Getter
public class GalacticBossConfigModule extends ArenaConfigModule {

    private ConfigSupplier<GunConfig> gunConfig;

    @Override
    public String getPath() {
        return "galacticBoss";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.gunConfig = service.registerConfig(GunConfig.class, "simulator.event.galacticBoss.gun");
    }

}
