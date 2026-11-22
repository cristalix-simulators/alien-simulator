package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.achievement.AchievementRequirementContext;
import dev.matswuuu.simulator.alien.alien.*;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.alien.alien.listener.*;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.alien.persistent.EvolutionCleanserDocument;
import dev.matswuuu.simulator.alien.alien.persistent.EvolutionSelectorDocument;
import dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsService;
import dev.matswuuu.simulator.alien.alien.stats.ProductionStatsRepository;
import dev.matswuuu.simulator.alien.booster.AlienBoosterThxHandler;
import dev.matswuuu.simulator.alien.config.AlienConfigModule;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.egg.GameEggFactory;
import dev.matswuuu.simulator.alien.egg.OfflineEggGrowDonateProcessor;
import dev.matswuuu.simulator.alien.egg.SkipEggGrowDonateProcessor;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueMetadata;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescuePlayerMetadataProvider;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossPlayerMetadataProvider;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerPlayerMetadataProvider;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionPlayerMetadataProvider;
import dev.matswuuu.simulator.alien.glossary.AlienGlossaryItemsPayloadListener;
import dev.matswuuu.simulator.alien.glossary.EggShopDetailsProvider;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorService;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenu;
import dev.matswuuu.simulator.alien.incubator.hint.IncubatorSlotHintTargetResolver;
import dev.matswuuu.simulator.alien.incubator.hint.MergeAlienHintTargetResolver;
import dev.matswuuu.simulator.alien.incubator.listener.ApplyEvolitePayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.ClearEvolutionPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.SetAlienLockedPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.InteractIncubatorSlotPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.MergeFactoryAliensPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.PlaceSlotOccupantPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.RemoveSlotOccupantPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.RequestIncubatorSlotItemsMenuPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.SkipEggGrowingPayloadListener;
import dev.matswuuu.simulator.alien.incubator.listener.autogrower.PlayerStructureClickAutoGrowerEventListener;
import dev.matswuuu.simulator.alien.incubator.listener.controlpanel.PlayerFlexibleNpcInteractControlPanelEventListener;
import dev.matswuuu.simulator.alien.mine.*;
import dev.matswuuu.simulator.alien.mine.config.MineRefresherFactory;
import dev.matswuuu.simulator.alien.mine.config.OreFactory;
import dev.matswuuu.simulator.alien.mine.config.evolite.EvoliteFactory;
import dev.matswuuu.simulator.alien.mine.config.pickaxe.OrePickaxeFactory;
import dev.matswuuu.simulator.alien.mine.guide.OwnedPickaxeGuideStageHandler;
import dev.matswuuu.simulator.alien.mine.config.rawitem.RawOreItemFactory;
import dev.matswuuu.simulator.alien.mine.config.ufo.UfoFactory;
import dev.matswuuu.simulator.alien.mine.donate.*;
import dev.matswuuu.simulator.alien.mine.listener.FakeBlockBreakOreEventListener;
import dev.matswuuu.simulator.alien.mine.listener.PlayerTycoonPlateCollisionOreInoutEventListener;
import dev.matswuuu.simulator.alien.mine.listener.PlayerZoneCollisionAfkEventListener;
import dev.matswuuu.simulator.alien.mine.persistent.*;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecyclingService;
import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.mine.ufo.UfoService;
import dev.matswuuu.simulator.alien.mine.ufo.listener.UfoWorldListener;
import dev.matswuuu.simulator.alien.moneybag.MoneyBagDonateProcessor;
import dev.matswuuu.simulator.alien.moneybag.MoneyDonateCustomizer;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.*;
import dev.matswuuu.simulator.alien.rebirth.AlienRebornHandler;
import dev.matswuuu.simulator.alien.requirement.handler.ApplyEvoliteRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.GrowAlienRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.MergeAlienRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.MineOreRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.PlaceEggRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.handler.RecycleOreRequirementHandler;
import dev.matswuuu.simulator.alien.requirement.listener.ApplyEvoliteGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.GrowAlienGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.MergeAlienGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.MineOreGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.PlaceEggGuideRequirementListener;
import dev.matswuuu.simulator.alien.requirement.listener.RecycleOreGuideRequirementListener;
import dev.matswuuu.simulator.alien.shop.handler.CountableItemShopHandler;
import dev.matswuuu.simulator.alien.shop.handler.EggShopHandler;
import dev.matswuuu.simulator.alien.shop.handler.OrePickaxeHandler;
import dev.matswuuu.simulator.battlepass.BattlePassRequirementContext;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.glossary.GlossaryCategory;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.player.statistics.StatisticsKey;
import dev.matswuuu.simulator.quest.QuestRequirementContext;
import dev.matswuuu.simulator.settings.listener.PlayerSettingsUpdatePayloadListener;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.util.TimeUtils;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class AlienSimulatorModule extends SimulatorModule<AlienConfigModule> {

    private AlienService alienService;
    private EggHatchingService eggHatchingService;
    private AutoGrowerService autoGrowerService;
    private AutoIncubatorService autoIncubatorService;
    private IncubatorService incubatorService;
    private OreService oreService;
    private OreRecyclingService oreRecyclingService;
    private UfoService ufoService;
    private ProductionStatsRepository productionStatsRepository;
    private AlienProductionStatsService productionStatsService;

    private IncubatorSlotMenu incubatorSlotMenu;
    private AutoGrowerMenu autoGrowerMenu;
    private AutoIncubatorSlotMenu autoIncubatorSlotMenu;
    private ControlPanelMenu controlPanelMenu;

    private final MongoDatabase c7xDatabase;

    public AlienSimulatorModule(Plugin plugin,
                                ObjectMapper objectMapper,
                                AlienConfigModule configModule,
                                MongoDatabase c7xDatabase) {
        super(plugin, objectMapper, configModule);
        this.c7xDatabase = c7xDatabase;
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
                notificationService,
                visualObjectService,
                configModule.getGameResourceConfig(),
                guideService,
                battlePassService,
                questService,
                boosterService,
                rebirthService,
                talentService,
                vipService,
                chatService,
                leaderboardService,
                rankService,
                incubatorService,
                autoGrowerService,
                autoIncubatorService,
                oreService,
                oreRecyclingService,
                alienService,
                eggHatchingService,
                ufoService,
                productionStatsService
        );
    }

    @Override
    protected SimulatorPlayerService<?> getPlayerService() {
        return new AlienSimulatorPlayerService(donateService, configModule.getPlayerConfig());
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();

        tutorialHintService.registerTargetResolver(new IncubatorSlotHintTargetResolver());
        HintData.REGISTRY.registerSubtype(IncubatorSlotHintData.TYPE, IncubatorSlotHintData.class);
        tutorialHintService.registerTargetResolver(new MergeAlienHintTargetResolver());
        HintData.REGISTRY.registerSubtype(MergeAlienHintData.TYPE, MergeAlienHintData.class);

        GameObject.REGISTRY.registerSubtype(AlienEgg.TYPE, AlienEgg.class);
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
        GameObject.REGISTRY.registerSubtype(Ore.TYPE, Ore.class);
        GameObject.REGISTRY.registerSubtype(RawOreItem.TYPE, RawOreItem.class);
        GameObject.REGISTRY.registerSubtype(OrePickaxe.TYPE, OrePickaxe.class);
        GameObject.REGISTRY.registerSubtype(Ufo.TYPE, ServerUfo.class);
        GameObject.REGISTRY.registerSubtype(Evolite.TYPE, Evolite.class);
        GameObject.REGISTRY.registerSubtype(EvolutionCleanser.TYPE, EvolutionCleanser.class);
        GameObject.REGISTRY.registerSubtype(EvolutionSelector.TYPE, EvolutionSelector.class);
        GameObject.REGISTRY.registerSubtype(MineRefresher.TYPE, MineRefresher.class);

        GameObjectDocument.REGISTRY.registerSubtype(AlienEgg.TYPE, GameEggDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Alien.TYPE, AlienDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Ore.TYPE, OreDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(RawOreItem.TYPE, RawOreItemDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(OrePickaxe.TYPE, OrePickaxeDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Ufo.TYPE, UfoDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(Evolite.TYPE, EvoliteDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(EvolutionCleanser.TYPE, EvolutionCleanserDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(EvolutionSelector.TYPE, EvolutionSelectorDocument.class);
        GameObjectDocument.REGISTRY.registerSubtype(MineRefresher.TYPE, MineRefresherDocument.class);

        requirementService.registerHandler(new GrowAlienRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new PlaceEggRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new MergeAlienRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new MineOreRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new RecycleOreRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
        }});
        requirementService.registerHandler(new ApplyEvoliteRequirementHandler() {{
            addDelegate(QuestRequirementContext.HANDLER);
            addDelegate(GuideRequirementContext.HANDLER);
            addDelegate(BattlePassRequirementContext.HANDLER);
            addDelegate(AchievementRequirementContext.HANDLER);
        }});
        requirementService.registerListener(new GrowAlienGuideRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
        }});
        requirementService.registerListener(new PlaceEggGuideRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
        }});
        requirementService.registerListener(new MergeAlienGuideRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
        }});
        requirementService.registerListener(new MineOreGuideRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
        }});
        requirementService.registerListener(new RecycleOreGuideRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
        }});
        requirementService.registerListener(new ApplyEvoliteGuideRequirementListener(requirementService) {{
            addDelegate(questRequirementDelegateListener);
            addDelegate(battlePassRequirementDelegateListener);
            addDelegate(guideRequirementDelegateListener);
            addDelegate(achievementRequirementDelegateListener);
        }});

        this.alienService = new AlienService(configModule.getAlienConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, () -> alienService.produceResources(), 0, 20);

        this.productionStatsRepository = new ProductionStatsRepository(
                c7xDatabase, objectMapper, configModule.getProductionStatsConfig(), executor);
        this.productionStatsService = new AlienProductionStatsService(
                configModule.getProductionStatsConfig(), productionStatsRepository);
        long productionStatsIntervalTicks = configModule.getProductionStatsConfig().get().getPersistIntervalSeconds() * 20L;
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, productionStatsService::persistDirty,
                productionStatsIntervalTicks, productionStatsIntervalTicks);

        registerStatConfig(configModule.getAlienConfig());
        gameObjectService.registerConfig(configModule.getEggConfig());
        gameObjectService.registerConfig(configModule.getOreConfig());
        gameObjectService.registerFactory(new AlienFactory(gameObjectService, statService, configModule.getAlienConfig()));
        gameObjectService.registerFactory(new AlienEvolutionFactory(statService, configModule.getAlienConfig()));
        gameObjectService.registerFactory(new GameEggFactory(gameObjectService, alienService));
        gameObjectService.registerFactory(new OreFactory());
        gameObjectService.registerFactory(new RawOreItemFactory());
        gameObjectService.registerFactory(new OrePickaxeFactory());
        gameObjectService.registerFactory(new UfoFactory());
        gameObjectService.registerFactory(new EvoliteFactory());
        gameObjectService.registerFactory(new EvolutionCleanserFactory());
        gameObjectService.registerFactory(new EvolutionSelectorFactory());
        gameObjectService.registerFactory(new MineRefresherFactory());

        this.incubatorService = new IncubatorService(
                visualObjectService,
                worldService,
                gameObjectService,
                (AlienSimulatorPlayerService) playerService,
                alienService,
                menuService,
                configModule.getIncubatorConfig(),
                requirementService,
                productionStatsService
        );
        this.eggHatchingService = new EggHatchingService(gameObjectService, worldService, incubatorService, requirementService, configModule.getEggConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, eggHatchingService::hatch, 0, 20);
        this.autoGrowerService = new AutoGrowerService(worldService, gameObjectService, eggHatchingService, incubatorService, alienService, configModule.getAutoGrowerConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, autoGrowerService::process, 0, 20 * 3);
        this.autoIncubatorService = new AutoIncubatorService(incubatorService, eggHatchingService, alienService, (AlienSimulatorPlayerService) playerService, requirementService, configModule.getIncubatorConfig());
        Bukkit.getScheduler().runTaskTimer(plugin, autoIncubatorService::process, 0, 20);

        this.oreService = new OreService(worldService, (AlienSimulatorPlayerService) playerService, gameObjectService, configModule.getOreConfig(), requirementService);
        Bukkit.getScheduler().runTaskTimer(plugin, oreService::updateOres, 0, 20);
        this.oreRecyclingService = new OreRecyclingService(visualObjectService, worldService, (AlienSimulatorPlayerService) playerService, gameObjectService, configModule.getOreConfig(), requirementService);
        Bukkit.getScheduler().runTaskTimer(plugin, oreRecyclingService::processRecycling, 0, 20);

        this.ufoService = new UfoService(oreService, gameObjectService);
        Bukkit.getScheduler().runTaskTimer(plugin, ufoService::tick, 0, 1);

        this.incubatorSlotMenu = new IncubatorSlotMenu(donateService, messageService, alienService);
        this.autoGrowerMenu = new AutoGrowerMenu(autoGrowerService, eggHatchingService, (AlienSimulatorPlayerService) playerService, messageService);
        this.autoIncubatorSlotMenu = new AutoIncubatorSlotMenu(autoIncubatorService, eggHatchingService, messageService);
        this.controlPanelMenu = new ControlPanelMenu(worldService, messageService, incubatorService, productionStatsService);

        shopService.registerShopHandler(new EggShopHandler((AlienSimulatorPlayerService) playerService, gameObjectService));
        shopService.registerShopHandler(new OrePickaxeHandler(oreService, gameObjectService));
        shopService.registerShopHandler(new CountableItemShopHandler(
                (AlienSimulatorPlayerService) playerService,
                gameObjectService,
                Set.of(
                        GameResource.class,
                        EvolutionCleanser.class,
                        EvolutionSelector.class,
                        AwakeningProtectionCatalyst.class
                )
        ));
        guideService.registerStageHandler(new OwnedPickaxeGuideStageHandler(guideService, requirementService, shopService));
        glossaryService.registerDetailsProvider(new EggShopDetailsProvider(gameObjectService, configModule.getShopConfig(), worldService));
        glossaryService.addCategory(GlossaryCategory.PET);
        glossaryService.addCategory(GlossaryCategory.AURA);
        glossaryService.addCategory(new GlossaryCategory("alien", SimulatorI18n.of(AlienI18n.GLOSSARY_CATEGORY_ALIEN), AlienDefinition.class));
        worldService.getWorlds().stream()
                .map(simulatorWorld -> simulatorWorld.getMap().getZone(AlienMergeZoneIntersectionListener.ZONE))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .forEach(zone -> zoneIntersectionService.addListener(new AlienMergeZoneIntersectionListener(zone)));
        rebirthService.setRebornHandler(new AlienRebornHandler(
                configModule.getRebirthConfig(),
                incubatorService,
                (AlienSimulatorPlayerService) playerService,
                gameObjectService,
                configModule.getGameResourceConfig(),
                productionStatsService
        ));

        boosterService.setBoosterThxHandler(new AlienBoosterThxHandler());

        donateService.registerProcessor(new AutoGrowerDonateProcessor());
        donateService.registerProcessor(new AutoMergeDonateProcessor(perkService));
        donateService.registerProcessor(new AdditionalSlotsDonateProcessor(perkService, incubatorService));
        donateService.registerProcessor(new EvolutionSelectorDonateProcessor(gameObjectService, (AlienSimulatorPlayerService) playerService));
        donateService.registerProcessor(new EvolutionCleanserDonateProcessor(gameObjectService, (AlienSimulatorPlayerService) playerService));
        donateService.registerProcessor(new OfflineIncomeDonateProcessor(perkService));
        donateService.registerProcessor(new AutoSellDonateProcessor(perkService));
        donateService.registerProcessor(new DonatePickaxeDonateProcessor(gameObjectService, oreService));
        donateService.registerProcessor(new DonateUfoDonateProcessor(gameObjectService, ufoService));
        donateService.registerProcessor(new OfflineRecyclerDonateProcessor(perkService));
        donateService.registerProcessor(new OfflineEggGrowDonateProcessor(perkService));
        donateService.registerProduct(SkipEggGrowDonateProcessor.createProduct(gameObjectService));
        donateService.registerProcessor(new SkipEggGrowDonateProcessor(eggHatchingService));
        donateService.registerProcessor(new MineralDoublerDonateProcessor(perkService));
        donateService.registerProcessor(new MineRefresherDonateProcessor(gameObjectService, (AlienSimulatorPlayerService) playerService));
        donateService.registerProcessor(new MineralBoxDonateProcessor(gameObjectService, (AlienSimulatorPlayerService) playerService));
        donateService.registerProcessor(new JetpackDonateProcessor(perkService));
        donateService.registerProcessor(new MoneyBagDonateProcessor());

        hudService.<AlienSimulatorPlayer>registerDataProvider("ethereum", simulatorPlayer ->
                simulatorPlayer.getResource("ethereum")
                        .map(GameResource::getValue)
                        .orElse(BigNumber.ZERO)
        );
        hudService.<AlienSimulatorPlayer>registerDataProvider("money", simulatorPlayer ->
            simulatorPlayer.getResource("money")
                    .map(GameResource::getValue)
                    .orElse(BigNumber.ZERO)
        );
        hudService.registerDataProvider("rebirth", SimulatorPlayer::getRebirth);
        hudService.registerDataProvider("top", simulatorPlayer ->
                leaderboardService.getLeaderboard("lb-money0")
                        .map(leaderboard -> leaderboard.getPlayerRank(simulatorPlayer.getId()))
                        .map(place -> place == -1 ? "#?" : "#" + (place + 1))
                        .orElse("#?")
        );
        hudService.registerDataProvider(StatisticsKey.PLAYTIME, simulatorPlayer ->
                TimeUtils.formatDuration(TimeUnit.MILLISECONDS,
                        simulatorPlayer.getStatistic(StatisticsKey.PLAYTIME).toLong())
        );
        hudService.registerDataProvider("location",
                simulatorPlayer -> simulatorPlayer.getCurrentWorld().getDisplayName());

        eventService.registerMetadataProvider(EggRescueMetadata.TYPE, new EggRescuePlayerMetadataProvider());
        eventService.registerMetadataProvider(GalacticBossMetadata.TYPE, new GalacticBossPlayerMetadataProvider());
        eventService.registerMetadataProvider(MeteorShowerMetadata.TYPE, new MeteorShowerPlayerMetadataProvider());
        eventService.registerMetadataProvider(StarExpeditionMetadata.TYPE, new StarExpeditionPlayerMetadataProvider());

        donateCustomizer.addCustomizer(new MoneyDonateCustomizer());
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        PluginManager pluginManager = plugin.getServer().getPluginManager();
        pluginManager.registerEvents(new PlayerStructureClickAutoGrowerEventListener(autoGrowerMenu), plugin);
        pluginManager.registerEvents(new PlayerFlexibleNpcInteractControlPanelEventListener(controlPanelMenu), plugin);
        pluginManager.registerEvents(new PlayerTycoonPlateCollisionSellEventListener(alienService), plugin);
        pluginManager.registerEvents(new PlayerTycoonPlateCollisionOreInoutEventListener(oreRecyclingService), plugin);
        pluginManager.registerEvents(new FakeBlockBreakOreEventListener(oreService), plugin);
        pluginManager.registerEvents(new PlayerZoneCollisionAfkEventListener(oreRecyclingService, hudService, configModule.getOreConfig()), plugin);
        pluginManager.registerEvents(new UfoWorldListener(ufoService), plugin);
    }

    @Override
    protected void registerMessageListeners() {
        super.registerMessageListeners();
        messageService.registerListener(new PlayerSettingsUpdatePayloadListener<>(settingsService, AlienPlayerSettings.class));
        messageService.registerListener(new DeleteItemsUpdatePayloadAlienListener((AlienSimulatorPlayerService) playerService));
        messageService.registerListener(new DeleteItemsUpdatePayloadEggListener((AlienSimulatorPlayerService) playerService, shopService));
        messageService.registerListener(new RequestLoadItemsAlienPayloadListener(inventoryMenu));
        messageService.registerListener(new RequestLoadItemsEggPayloadListener(inventoryMenu));
        messageService.registerListener(new InteractIncubatorSlotPayloadListener(incubatorSlotMenu, autoIncubatorSlotMenu));
        messageService.registerListener(new RequestIncubatorSlotItemsMenuPayloadListener(eggHatchingService, messageService));
        messageService.registerListener(new PlaceSlotOccupantPayloadListener(eggHatchingService, incubatorService));
        messageService.registerListener(new RemoveSlotOccupantPayloadListener(incubatorService));
        messageService.registerListener(new MergeFactoryAliensPayloadListener(incubatorService));
        messageService.registerListener(new ApplyEvolitePayloadListener(incubatorService, incubatorSlotMenu, alienService, menuService));
        messageService.registerListener(new ClearEvolutionPayloadListener(incubatorService, incubatorSlotMenu, menuService));
        messageService.registerListener(new SetAlienLockedPayloadListener(incubatorService, incubatorSlotMenu, menuService));
        messageService.registerListener(new SkipEggGrowingPayloadListener(donateService, messageService));
        messageService.registerListener(new MineRefresherUseItemHandler((AlienSimulatorPlayerService) playerService, oreService, messageService, requirementService));
        messageService.registerListener(new AlienInfoPayloadListener(alienService, gameObjectService, messageService));
        messageService.registerListener(new AlienGlossaryItemsPayloadListener(glossaryMenu, gameObjectService, messageService, alienService));
    }

}
