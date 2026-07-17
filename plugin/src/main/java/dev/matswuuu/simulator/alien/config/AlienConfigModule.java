package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.alien.config.AlienConfig;
import dev.matswuuu.simulator.alien.egg.config.GameEggConfig;
import dev.matswuuu.simulator.alien.incubator.config.AutoGrowerConfig;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorConfig;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.player.config.PlayerConfig;
import dev.matswuuu.simulator.alien.shop.config.ShopConfig;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonConfig;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonConfig;
import dev.matswuuu.simulator.alien.visual.text.VisualTextConfig;
import dev.matswuuu.simulator.config.ConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

@Getter
public class AlienConfigModule extends ConfigModule {

    private ConfigSupplier<PlayerConfig> playerConfig;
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
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.playerConfig = service.registerConfig(PlayerConfig.class, "simulator.player");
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
