package dev.matswuuu.simulator.alien;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolutionFactory;
import dev.matswuuu.simulator.alien.alien.AlienFactory;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.listener.DeleteItemsUpdatePayloadAlienListener;
import dev.matswuuu.simulator.alien.alien.listener.PlayerTycoonPlateCollisionSellEventListener;
import dev.matswuuu.simulator.alien.alien.listener.RequestLoadItemsAlienPayloadListener;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.config.AlienConfigModule;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.egg.GameEggFactory;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.game.PlayerService;
import dev.matswuuu.simulator.alien.game.listener.RequestLoadItemsOtherPayloadListener;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.listener.InteractIncubatorSlotPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.PlaceSlotOccupantPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.autogrower.PlayerStructureClickAutoGrowerEventListener;
import dev.matswuuu.simulator.alien.incubator.listener.RequestIncubatorSlotItemsMenuPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.RemoveSlotOccupantPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.SkipEggGrowingPayloadListener;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerFactory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.alien.shop.ShopMenu;
import dev.matswuuu.simulator.alien.shop.ShopService;
import dev.matswuuu.simulator.alien.shop.handler.EggShopHandler;
import dev.matswuuu.simulator.alien.shop.listener.PlayerFlexibleNpcInteractShopEventListener;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.alien.visual.donate.listener.ClickDonateButtonPayloadListener;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.alien.visual.tutorial.listener.ClickTutorialButtonPayloadListener;
import dev.matswuuu.simulator.alien.visual.text.VisualTextManager;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

public class AlienSimulatorModule extends SimulatorModule<AlienConfigModule> {

    private PlayerService playerService;
    private AlienService alienService;
    private EggHatchingService eggHatchingService;
    private AutoGrowerService autoGrowerService;
    private ShopService shopService;
    private IncubatorService incubatorService;
    private DonateButtonManager donateButtonManager;
    private TutorialButtonManager tutorialButtonManager;
    private VisualTextManager visualTextManager;

    private ShopMenu shopMenu;
    private IncubatorSlotMenu incubatorSlotMenu;
    private AutoGrowerMenu autoGrowerMenu;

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
                statService,
                gameObjectService,
                auraService,
                visualObjectService,
                configModule.getGameResourceConfig(),
                playerService,
                incubatorService,
                autoGrowerService
        );
    }

    @Override
    protected void registerBeans() {
        GameObject.REGISTRY.registerSubtype(GameEgg.TYPE, GameEgg.class);
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);

        GameObjectDocument.REGISTRY.registerSubtype(GameEgg.TYPE, GameEggDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Alien.TYPE, AlienDocument.class);

        gameObjectService.registerConfig(configModule.getAlienConfig());
        gameObjectService.registerConfig(configModule.getEggConfig());
        gameObjectService.registerFactory(new AlienFactory(gameObjectService));
        gameObjectService.registerFactory(new AlienEvolutionFactory());
        gameObjectService.registerFactory(new GameEggFactory(gameObjectService));

        this.playerService = new PlayerService(configModule.getPlayerConfig());
        this.alienService = new AlienService(configModule.getAlienConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, () -> alienService.produceResources(), 0, 20);
        this.incubatorService = new IncubatorService(
                visualObjectService,
                worldService,
                gameObjectService,
                playerService,
                configModule.getIncubatorConfig()
        );
        this.eggHatchingService = new EggHatchingService(gameObjectService, incubatorService);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> eggHatchingService.hatch(), 0, 20);
        this.autoGrowerService = new AutoGrowerService(worldService, gameObjectService, incubatorService, configModule.getAutoGrowerConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, () -> autoGrowerService.process(), 0, 20 * 3);

        EggShopHandler eggShopHandler = new EggShopHandler(playerService);
        this.shopService = new ShopService(
                gameObjectService,
                resourceService,
                Set.of(eggShopHandler),
                configModule.getShopConfig()
        );
        this.donateButtonManager = new DonateButtonManager(visualObjectService, worldService, configModule.getDonateButtonConfig());
        this.tutorialButtonManager = new TutorialButtonManager(visualObjectService, worldService, configModule.getTutorialButtonConfig());
        this.visualTextManager = new VisualTextManager(visualObjectService, worldService, configModule.getVisualTextConfig());

        this.shopMenu = new ShopMenu(shopService, menuService, messageService);
        this.incubatorSlotMenu = new IncubatorSlotMenu(incubatorService, messageService);
        this.autoGrowerMenu = new AutoGrowerMenu(autoGrowerService, playerService, messageService);

        donateService.registerProcessor(new AutoGrowerDonateProcessor());

        hudUpdater.<AlienSimulatorPlayer>registerDataProvider("ethereum",
                simulatorPlayer -> simulatorPlayer.getResource("ethereum").getValue().getFormatted());
        hudUpdater.<AlienSimulatorPlayer>registerDataProvider("money",
                simulatorPlayer -> simulatorPlayer.getResource("money").getValue().getFormatted());
        hudUpdater.registerDataProvider("rebirth", SimulatorPlayer::getRebirth);
    }

    @Override
    protected void registerEventListeners(PluginManager pluginManager) {
        super.registerEventListeners(pluginManager);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractShopEventListener(shopMenu), plugin);
        pluginManager.registerEvents(new PlayerStructureClickAutoGrowerEventListener(autoGrowerMenu), plugin);
        pluginManager.registerEvents(new PlayerTycoonPlateCollisionSellEventListener(alienService), plugin);
    }

    @Override
    protected void registerMessageListeners(MessageService messageService) {
        super.registerMessageListeners(messageService);
        messageService.registerListener(new DeleteItemsUpdatePayloadAlienListener(playerService));
        messageService.registerListener(new RequestLoadItemsAlienPayloadListener(messageService));
        messageService.registerListener(new RequestLoadItemsOtherPayloadListener(messageService));
        messageService.registerListener(new InteractIncubatorSlotPayloadListener(incubatorSlotMenu));
        messageService.registerListener(new RequestIncubatorSlotItemsMenuPayloadListener(messageService));
        messageService.registerListener(new PlaceSlotOccupantPayloadListener(incubatorService));
        messageService.registerListener(new RemoveSlotOccupantPayloadListener(incubatorService));
        messageService.registerListener(new SkipEggGrowingPayloadListener(donateService));
        messageService.registerListener(new ClickDonateButtonPayloadListener(donateButtonManager));
        messageService.registerListener(new ClickTutorialButtonPayloadListener(tutorialButtonManager));
    }

}
