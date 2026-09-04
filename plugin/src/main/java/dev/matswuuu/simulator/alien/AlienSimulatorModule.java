package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolutionFactory;
import dev.matswuuu.simulator.alien.alien.AlienFactory;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.OfflineIncomeDonateProcessor;
import dev.matswuuu.simulator.alien.alien.listener.AlienMergeZoneIntersectionListener;
import dev.matswuuu.simulator.alien.alien.listener.DeleteItemsUpdatePayloadAlienListener;
import dev.matswuuu.simulator.alien.alien.listener.PlayerTycoonPlateCollisionSellEventListener;
import dev.matswuuu.simulator.alien.alien.listener.RequestLoadItemsAlienPayloadListener;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.config.AlienConfigModule;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.GameEggFactory;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.glossary.EggShopDetailsProvider;
import dev.matswuuu.simulator.alien.glossary.GlossaryMenu;
import dev.matswuuu.simulator.alien.glossary.GlossaryService;
import dev.matswuuu.simulator.alien.glossary.LootBoxDetailsProvider;
import dev.matswuuu.simulator.alien.glossary.command.OpenGlossaryMenuCommand;
import dev.matswuuu.simulator.alien.glossary.listener.PlayerFlexibleNpcInteractGlossaryEventListener;
import dev.matswuuu.simulator.alien.incubator.AdditionalSlotsDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.AutoMergeDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.alien.incubator.listener.InteractIncubatorSlotPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.MergeFactoryAliensPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.PlaceSlotOccupantPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.RemoveSlotOccupantPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.RequestIncubatorSlotItemsMenuPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.autogrower.PlayerStructureClickAutoGrowerEventListener;
import dev.matswuuu.simulator.alien.mine.*;
import dev.matswuuu.simulator.alien.mine.config.OreFactory;
import dev.matswuuu.simulator.alien.mine.config.evolite.EvoliteFactory;
import dev.matswuuu.simulator.alien.mine.config.pickaxe.OrePickaxeFactory;
import dev.matswuuu.simulator.alien.mine.config.rawitem.RawOreItemFactory;
import dev.matswuuu.simulator.alien.mine.config.ufo.UfoFactory;
import dev.matswuuu.simulator.alien.mine.listener.FakeBlockBreakOreEventListener;
import dev.matswuuu.simulator.alien.mine.listener.PlayerTycoonPlateCollisionOreInoutEventListener;
import dev.matswuuu.simulator.alien.mine.listener.PlayerZoneCollisionAfkEventListener;
import dev.matswuuu.simulator.alien.mine.persistent.*;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecyclingService;
import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.mine.ufo.UfoService;
import dev.matswuuu.simulator.alien.mine.ufo.listener.UfoWorldListener;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerFactory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.alien.player.JetpackDonateProcessor;
import dev.matswuuu.simulator.alien.rebirth.AlienRebornHandler;
import dev.matswuuu.simulator.alien.shop.ShopMenu;
import dev.matswuuu.simulator.alien.shop.ShopService;
import dev.matswuuu.simulator.alien.shop.handler.EggShopHandler;
import dev.matswuuu.simulator.alien.shop.handler.OrePickaxeHandler;
import dev.matswuuu.simulator.alien.shop.listener.PlayerFlexibleNpcInteractShopEventListener;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.util.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.IBukkitCommanderService;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.concurrent.TimeUnit;

public class AlienSimulatorModule extends SimulatorModule<AlienConfigModule> {

    private AlienService alienService;
    private EggHatchingService eggHatchingService;
    private AutoGrowerService autoGrowerService;
    private ShopService shopService;
    private IncubatorService incubatorService;
    private OreService oreService;
    private OreRecyclingService oreRecyclingService;
    private UfoService ufoService;

    private ShopMenu shopMenu;
    private IncubatorSlotMenu incubatorSlotMenu;
    private AutoGrowerMenu autoGrowerMenu;
    private GlossaryMenu glossaryMenu;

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
                playerService,
                resourcePackService,
                statService,
                gameObjectService,
                auraService,
                petService,
                perkService,
                eventService,
                settingsService,
                visualObjectService,
                configModule.getGameResourceConfig(),
                incubatorService,
                autoGrowerService,
                oreService,
                oreRecyclingService,
                alienService,
                ufoService
        );
    }

    @Override
    protected SimulatorPlayerService<?> getPlayerService() {
        return new AlienSimulatorPlayerService(donateService, configModule.getPlayerConfig());
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        GameObject.REGISTRY.registerSubtype(AlienEgg.TYPE, AlienEgg.class);
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
        GameObject.REGISTRY.registerSubtype(Ore.TYPE, Ore.class);
        GameObject.REGISTRY.registerSubtype(RawOreItem.TYPE, RawOreItem.class);
        GameObject.REGISTRY.registerSubtype(OrePickaxe.TYPE, OrePickaxe.class);
        GameObject.REGISTRY.registerSubtype(Ufo.TYPE, ServerUfo.class);
        GameObject.REGISTRY.registerSubtype(Evolite.TYPE, Evolite.class);

        GameObjectDocument.REGISTRY.registerSubtype(AlienEgg.TYPE, GameEggDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Alien.TYPE, AlienDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Ore.TYPE, OreDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(RawOreItem.TYPE, RawOreItemDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(OrePickaxe.TYPE, OrePickaxeDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Ufo.TYPE, UfoDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Evolite.TYPE, EvoliteDocument.class);

        this.alienService = new AlienService(configModule.getAlienConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, () -> alienService.produceResources(), 0, 20);

        registerStatConfig(configModule.getAlienConfig());
        gameObjectService.registerConfig(configModule.getEggConfig());
        gameObjectService.registerConfig(configModule.getOreConfig());
        gameObjectService.registerFactory(new AlienFactory(gameObjectService, statService));
        gameObjectService.registerFactory(new AlienEvolutionFactory(statService));
        gameObjectService.registerFactory(new GameEggFactory(gameObjectService, alienService));
        gameObjectService.registerFactory(new OreFactory());
        gameObjectService.registerFactory(new RawOreItemFactory());
        gameObjectService.registerFactory(new OrePickaxeFactory());
        gameObjectService.registerFactory(new UfoFactory());
        gameObjectService.registerFactory(new EvoliteFactory());

        this.incubatorService = new IncubatorService(
                visualObjectService,
                worldService,
                gameObjectService,
                (AlienSimulatorPlayerService) playerService,
                alienService,
                configModule.getIncubatorConfig()
        );
        this.eggHatchingService = new EggHatchingService(gameObjectService, worldService, incubatorService);
        Bukkit.getScheduler().runTaskTimer(plugin, eggHatchingService::hatch, 0, 20);
        this.autoGrowerService = new AutoGrowerService(worldService, gameObjectService, incubatorService, alienService, configModule.getAutoGrowerConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, autoGrowerService::process, 0, 20 * 3);

        this.oreService = new OreService(worldService, (AlienSimulatorPlayerService) playerService, gameObjectService, configModule.getOreConfig());
        this.oreRecyclingService = new OreRecyclingService(visualObjectService, worldService, (AlienSimulatorPlayerService) playerService, gameObjectService, configModule.getOreConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, oreRecyclingService::processRecycling, 0, 20);

        this.ufoService = new UfoService(oreService, gameObjectService);
        Bukkit.getScheduler().runTaskTimer(plugin, ufoService::tick, 0, 1);

        EggShopHandler eggShopHandler = new EggShopHandler((AlienSimulatorPlayerService) playerService);
        OrePickaxeHandler orePickaxeHandler = new OrePickaxeHandler(oreService);
        this.shopService = new ShopService(
                gameObjectService,
                playerService,
                Set.of(eggShopHandler, orePickaxeHandler),
                configModule.getShopConfig()
        );
        Bukkit.getScheduler().runTaskTimer(plugin, oreService::updateOres, 0, 20);

        this.shopMenu = new ShopMenu(shopService, menuService, messageService);
        this.incubatorSlotMenu = new IncubatorSlotMenu(donateService, messageService);
        this.autoGrowerMenu = new AutoGrowerMenu(autoGrowerService, (AlienSimulatorPlayerService) playerService, messageService);
        GlossaryService glossaryService = new GlossaryService();
        glossaryService.registerDetailsProvider(new EggShopDetailsProvider(gameObjectService, configModule.getShopConfig(), worldService));
        glossaryService.registerDetailsProvider(new LootBoxDetailsProvider(lootBoxService, worldService));
        this.glossaryMenu = new GlossaryMenu(gameObjectService, worldService, messageService, glossaryService);

        zoneIntersectionService.addListener(new AlienMergeZoneIntersectionListener(hudService, worldService));
        rebirthService.setRebornHandler(new AlienRebornHandler());

        donateService.registerProcessor(new AutoGrowerDonateProcessor());
        donateService.registerProcessor(new AutoMergeDonateProcessor());
        donateService.registerProcessor(new AdditionalSlotsDonateProcessor(incubatorService));
        donateService.registerProcessor(new OfflineIncomeDonateProcessor());
        donateService.registerProcessor(new DonatePickaxeDonateProcessor(gameObjectService, oreService));
        donateService.registerProcessor(new DonateUfoDonateProcessor(gameObjectService, ufoService));
        donateService.registerProcessor(new OfflineRecyclerDonateProcessor());
        donateService.registerProcessor(new JetpackDonateProcessor());

        hudService.<AlienSimulatorPlayer>registerDataProvider("ethereum",
                simulatorPlayer -> simulatorPlayer.requireResource("ethereum").getValue().getFormatted());
        hudService.<AlienSimulatorPlayer>registerDataProvider("money",
                simulatorPlayer -> simulatorPlayer.requireResource("money").getValue().getFormatted());
        hudService.registerDataProvider("rebirth", SimulatorPlayer::getRebirth);
        hudService.registerDataProvider("top", simulatorPlayer -> "#?"); // or #number
        hudService.registerDataProvider(StatisticsKey.PLAYTIME,
                simulatorPlayer -> TimeUtils.formatDuration(TimeUnit.MILLISECONDS, simulatorPlayer.getStatistic(StatisticsKey.PLAYTIME).toLong()));
        hudService.registerDataProvider("location",
                simulatorPlayer -> simulatorPlayer.getCurrentWorld().getDisplayName());
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractShopEventListener(shopMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractGlossaryEventListener(glossaryMenu), plugin);
        pluginManager.registerEvents(new PlayerStructureClickAutoGrowerEventListener(autoGrowerMenu), plugin);
        pluginManager.registerEvents(new PlayerTycoonPlateCollisionSellEventListener(alienService), plugin);
        pluginManager.registerEvents(new PlayerTycoonPlateCollisionOreInoutEventListener(oreRecyclingService), plugin);
        pluginManager.registerEvents(new FakeBlockBreakOreEventListener(oreService), plugin);
        pluginManager.registerEvents(new PlayerZoneCollisionAfkEventListener(oreRecyclingService, hudService, configModule.getOreConfig()), plugin);
        pluginManager.registerEvents(new UfoWorldListener(ufoService), plugin);
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();
        messageService.registerListener(new DeleteItemsUpdatePayloadAlienListener((AlienSimulatorPlayerService) playerService));
        messageService.registerListener(new RequestLoadItemsAlienPayloadListener(inventoryMenu));
        messageService.registerListener(new InteractIncubatorSlotPayloadListener(incubatorSlotMenu));
        messageService.registerListener(new RequestIncubatorSlotItemsMenuPayloadListener(messageService));
        messageService.registerListener(new PlaceSlotOccupantPayloadListener(incubatorService));
        messageService.registerListener(new RemoveSlotOccupantPayloadListener(incubatorService));
        messageService.registerListener(new MergeFactoryAliensPayloadListener(incubatorService));
    }

    @Override
    protected void registerCommands() {
        super.registerCommands();
        IBukkitCommanderService commanderService = CoreApi.get().getService(IBukkitCommanderService.class);
        commanderService.registerCommand(new OpenGlossaryMenuCommand(glossaryMenu));
    }

}
