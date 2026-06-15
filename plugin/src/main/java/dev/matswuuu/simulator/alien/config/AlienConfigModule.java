package dev.matswuuu.simulator.alien.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.alien.egg.GameEggConfig;
import dev.matswuuu.simulator.alien.incubator.IncubatorConfig;
import dev.matswuuu.simulator.alien.shop.config.ShopConfig;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonConfig;
import dev.matswuuu.simulator.alien.visual.text.VisualTextConfig;
import dev.matswuuu.simulator.config.ConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

@Getter
public class AlienConfigModule extends ConfigModule {

    private ConfigSupplier<GameEggConfig> eggConfig;
    private ConfigSupplier<ShopConfig> shopConfig;
    private ConfigSupplier<DonateButtonConfig> donateButtonConfig;
    private ConfigSupplier<VisualTextConfig> visualTextConfig;
    private ConfigSupplier<IncubatorConfig> incubatorSlotConfig;

    public AlienConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.eggConfig = service.registerConfig(GameEggConfig.class, "simulator.egg");
        this.shopConfig = service.registerConfig(ShopConfig.class, "simulator.shop");
        this.donateButtonConfig = service.registerConfig(DonateButtonConfig.class, "simulator.visual.donateButton");
        this.visualTextConfig = service.registerConfig(VisualTextConfig.class, "simulator.visual.text");
        this.incubatorSlotConfig = service.registerConfig(IncubatorConfig.class, "simulator.visual.incubatorSlot");
    }

}
