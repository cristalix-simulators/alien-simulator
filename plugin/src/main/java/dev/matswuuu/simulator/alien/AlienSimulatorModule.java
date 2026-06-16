package dev.matswuuu.simulator.alien;

import dev.matswuuu.message.queue.DeferredMessageHandler;
import dev.matswuuu.message.queue.QueueInfo;
import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.alien.alien.AlienEvolutionFactory;
import dev.matswuuu.simulator.alien.config.AlienConfigModule;
import dev.matswuuu.simulator.alien.egg.GameEggFactory;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerFactory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.alien.shop.ShopMenu;
import dev.matswuuu.simulator.alien.shop.ShopService;
import dev.matswuuu.simulator.alien.shop.handler.EggShopHandler;
import dev.matswuuu.simulator.alien.shop.listener.PlayerFlexibleNpcInteractShopEventListener;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.alien.visual.text.VisualTextManager;
import dev.matswuuu.simulator.game.resource.GameResourceFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

public class AlienSimulatorModule extends SimulatorModule<AlienConfigModule> {

    private ShopService shopService;
    private IncubatorService incubatorService;
    private DonateButtonManager donateButtonManager;
    private VisualTextManager visualTextManager;

    private ShopMenu shopMenu;

    public AlienSimulatorModule(Plugin plugin,
                                ObjectMapper objectMapper,
                                AlienConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    protected SimulatorPlayerFactory<?> getPlayerFactory() {
        return new AlienSimulatorPlayerFactory();
    }

    @Override
    protected SimulatorPlayerInitializer<?> getPlayerInitializer() {
        return new AlienSimulatorPlayerInitializer(
                worldService,
                resourcePackService,
                gameObjectService,
                auraService,
                visualObjectService,
                configModule.getGameResourceConfig(),
                incubatorService
        );
    }

    @Override
    protected void registerBeans() {
        gameObjectService.registerConfig(configModule.getEggConfig());
        gameObjectService.registerFactory(new AlienEvolutionFactory());
        gameObjectService.registerFactory(new GameEggFactory(gameObjectService));

        this.incubatorService = new IncubatorService(visualObjectService, worldService, configModule.getIncubatorSlotConfig());

        EggShopHandler eggShopHandler = new EggShopHandler(incubatorService);
        this.shopService = new ShopService(
                gameObjectService,
                resourceService,
                Set.of(eggShopHandler),
                configModule.getShopConfig()
        );
        this.donateButtonManager = new DonateButtonManager(visualObjectService, worldService, configModule.getDonateButtonConfig());
        this.visualTextManager = new VisualTextManager(visualObjectService, worldService, configModule.getVisualTextConfig());

        this.shopMenu = new ShopMenu(shopService, menuService, messageService);
    }

    @Override
    protected void registerEventListeners(PluginManager pluginManager) {
        super.registerEventListeners(pluginManager);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractShopEventListener(shopMenu), plugin);
    }

}
