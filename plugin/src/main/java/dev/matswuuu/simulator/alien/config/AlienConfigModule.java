package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.alien.stats.ProductionStatsConfig;
import dev.matswuuu.simulator.alien.egg.config.AlienEggConfig;
import dev.matswuuu.simulator.alien.incubator.config.AutoGrowerConfig;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.config.ConfigDirectory;
import dev.matswuuu.simulator.config.ConfigModule;
import dev.matswuuu.simulator.guide.config.GuideConfig;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Predicate;

@Getter
public class AlienConfigModule extends ConfigModule {

    private ConfigSupplier<AlienEggConfig> eggConfig;
    private ConfigSupplier<AlienConfig> alienConfig;
    private ConfigSupplier<IncubatorConfig> incubatorConfig;
    private ConfigSupplier<AutoGrowerConfig> autoGrowerConfig;
    private ConfigSupplier<OreConfig> oreConfig;
    private ConfigSupplier<ProductionStatsConfig> productionStatsConfig;

    public AlienConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    public AlienConfigModule(ObjectMapper objectMapper,
                             String username,
                             String token,
                             String gitUrl,
                             String branch) {
        super(objectMapper, username, token, gitUrl, branch);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        String configDir = ConfigDirectory.require();
        PathMatcher configDirMatcher = ConfigDirectory.matcher(configDir);
        PathMatcher eventMatcher = ConfigDirectory.matcher(configDir, "event/**");
        return path -> ConfigDirectory.rootMatcher().matches(path)
                || (configDirMatcher.matches(path) && !eventMatcher.matches(path));
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.eggConfig = service.registerConfig(AlienEggConfig.class, "simulator.egg");
        this.alienConfig = service.registerConfig(AlienConfig.class, "simulator.alien");
        this.incubatorConfig = service.registerConfig(IncubatorConfig.class, "simulator.incubator");
        this.autoGrowerConfig = service.registerConfig(AutoGrowerConfig.class, "simulator.incubator.autoGrower");
        this.oreConfig = service.registerConfig(OreConfig.class, "simulator.ore");
        this.productionStatsConfig = service.registerConfig(ProductionStatsConfig.class, "simulator.alien.productionStats");
    }

}
