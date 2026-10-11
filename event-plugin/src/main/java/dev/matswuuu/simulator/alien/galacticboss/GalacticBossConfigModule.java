package dev.matswuuu.simulator.alien.galacticboss;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.galacticboss.config.GalacticBossConfig;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import dev.matswuuu.simulator.alien.game.gun.config.GunConfig;
import dev.matswuuu.simulator.event.config.ArenaConfigModule;
import lombok.Getter;

@Getter
public class GalacticBossConfigModule extends ArenaConfigModule {

    private ConfigSupplier<GunConfig> gunConfig;
    private ConfigSupplier<GalacticBossConfig> galacticBossConfig;
    private ConfigSupplier<HydraConfig> hydraConfig;

    @Override
    public String getPath() {
        return "galacticBoss";
    }

    @Override
    public void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.gunConfig = service.registerConfig(GunConfig.class, "simulator.event.galacticBoss.gun");
        this.galacticBossConfig = service.registerConfig(GalacticBossConfig.class, "simulator.event.galacticBoss");
        this.hydraConfig = service.registerConfig(HydraConfig.class, "simulator.event.galacticBoss.hydra");
    }

}
