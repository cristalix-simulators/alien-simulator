package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.egg.config.GameEggConfig;
import dev.matswuuu.simulator.alien.incubator.config.AutoGrowerConfig;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.shop.config.ShopConfig;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonConfig;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonConfig;
import dev.matswuuu.simulator.alien.visual.text.VisualTextConfig;
import dev.matswuuu.simulator.config.ConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Predicate;

@Getter
public class AlienConfigModule extends ConfigModule {

    private static final PathMatcher ROOT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/*");
    private static final PathMatcher PATH_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/alien/**");
    private static final PathMatcher EVENT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/alien/event/**");

    private ConfigSupplier<GameEggConfig> eggConfig;
    private ConfigSupplier<AlienConfig> alienConfig;
    private ConfigSupplier<ShopConfig> shopConfig;
    private ConfigSupplier<IncubatorConfig> incubatorConfig;
    private ConfigSupplier<AutoGrowerConfig> autoGrowerConfig;
    private ConfigSupplier<OreConfig> oreConfig;
    private ConfigSupplier<DonateButtonConfig> donateButtonConfig;
    private ConfigSupplier<TutorialButtonConfig> tutorialButtonConfig;
    private ConfigSupplier<VisualTextConfig> visualTextConfig;

    public AlienConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return path -> ROOT_MATCHER.matches(path) || (PATH_MATCHER.matches(path) && !EVENT_MATCHER.matches(path));
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.eggConfig = service.registerConfig(GameEggConfig.class, "simulator.egg");
        this.alienConfig = service.registerConfig(AlienConfig.class, "simulator.alien");
        this.shopConfig = service.registerConfig(ShopConfig.class, "simulator.shop");
        this.incubatorConfig = service.registerConfig(IncubatorConfig.class, "simulator.incubator");
        this.autoGrowerConfig = service.registerConfig(AutoGrowerConfig.class, "simulator.incubator.autoGrower");
        this.oreConfig = service.registerConfig(OreConfig.class, "simulator.ore");
        this.donateButtonConfig = service.registerConfig(DonateButtonConfig.class, "simulator.visual.donateButton");
        this.tutorialButtonConfig = service.registerConfig(TutorialButtonConfig.class, "simulator.visual.tutorialButton");
        this.visualTextConfig = service.registerConfig(VisualTextConfig.class, "simulator.visual.text");
    }

}
