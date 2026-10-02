package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.eggrescue.EggRescueConfigModule;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionMetadata;
import dev.matswuuu.simulator.alien.galacticboss.GalacticBossConfigModule;
import dev.matswuuu.simulator.alien.meteorshower.MeteorShowerConfigModule;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionConfigModule;
import dev.matswuuu.simulator.config.ConfigModule;
import dev.matswuuu.simulator.event.config.EventConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.Map;
import java.util.function.Predicate;

@Getter
public class AlienEventConfigModule extends EventConfigModule {

    private static final PathMatcher ROOT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/*");
    private static final PathMatcher EVENT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/alien/event/**");
    private static final PathMatcher EVENT_JSON_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/alien/event.json");


    public AlienEventConfigModule(ObjectMapper objectMapper) {
        super(
                objectMapper,
                Map.of(
                        MeteorShowerMetadata.TYPE, new MeteorShowerConfigModule(),
                        StarExpeditionMetadata.TYPE, new StarExpeditionConfigModule(),
                        EggRescueMetadata.TYPE, new EggRescueConfigModule(),
                        GalacticBossMetadata.TYPE, new GalacticBossConfigModule()
                )
        );
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return path -> ROOT_MATCHER.matches(path)
                || EVENT_MATCHER.matches(path)
                || EVENT_JSON_MATCHER.matches(path);
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
    }

}
