package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsService;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorService;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecyclingService;
import dev.matswuuu.simulator.alien.mine.ufo.UfoService;
import dev.matswuuu.simulator.battlepass.BattlePassService;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.chat.ChatService;
import dev.matswuuu.simulator.event.EventService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.AuraService;
import dev.matswuuu.simulator.game.perk.PerkService;
import dev.matswuuu.simulator.game.pet.PetService;
import dev.matswuuu.simulator.game.resource.config.GameResourceConfig;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.achievement.AchievementService;
import dev.matswuuu.simulator.leaderboard.LeaderboardService;
import dev.matswuuu.simulator.rank.RankService;
import dev.matswuuu.simulator.notification.GameNotificationService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.rebirth.RebirthService;
import dev.matswuuu.simulator.rebirth.talent.TalentService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.settings.PlayerSettingsService;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.vip.VipService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class AlienSimulatorPlayerInitializer extends SimulatorPlayerInitializer<AlienSimulatorPlayer> {

    public static final String BIND_CATEGORY = AlienI18n.BIND_CATEGORY;

    private final IncubatorService incubatorService;
    private final AutoGrowerService autoGrowerService;
    private final AutoIncubatorService autoIncubatorService;
    private final OreService oreService;
    private final OreRecyclingService oreRecyclingService;
    private final AlienService alienService;
    private final EggHatchingService eggHatchingService;
    private final UfoService ufoService;
    private final AlienProductionStatsService productionStatsService;

    public AlienSimulatorPlayerInitializer(SimulatorWorldService worldService,
                                           SimulatorPlayerService<?> playerService,
                                           ResourcePackService resourcePackService,
                                           StatService statService,
                                           GameObjectService gameObjectService,
                                           AuraService auraService,
                                           PetService petService,
                                           PerkService perkService,
                                           EventService eventService,
                                           PlayerSettingsService settingsService,
                                           GameNotificationService notificationService,
                                           VisualObjectService visualObjectService,
                                           ConfigSupplier<GameResourceConfig> resourceConfig,
                                           GuideService guideService,
                                           BattlePassService battlePassService,
                                           QuestService questService,
                                           BoosterService boosterService,
                                           RebirthService rebirthService,
                                           TalentService talentService,
                                           VipService vipService,
                                           ChatService chatService,
                                           LeaderboardService leaderboardService,
                                           RankService rankService,
                                           IncubatorService incubatorService,
                                           AutoGrowerService autoGrowerService,
                                           AutoIncubatorService autoIncubatorService,
                                           OreService oreService,
                                           OreRecyclingService oreRecyclingService,
                                           AlienService alienService,
                                           EggHatchingService eggHatchingService,
                                           UfoService ufoService,
                                           AlienProductionStatsService productionStatsService) {
        super(
                BIND_CATEGORY,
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
                resourceConfig,
                guideService,
                battlePassService,
                questService,
                boosterService,
                rebirthService,
                talentService,
                vipService,
                chatService,
                leaderboardService,
                rankService
        );
        this.incubatorService = incubatorService;
        this.autoGrowerService = autoGrowerService;
        this.autoIncubatorService = autoIncubatorService;
        this.oreService = oreService;
        this.oreRecyclingService = oreRecyclingService;
        this.alienService = alienService;
        this.eggHatchingService = eggHatchingService;
        this.ufoService = ufoService;
        this.productionStatsService = productionStatsService;
    }

    @Override
    public void initializeData(AlienSimulatorPlayer simulatorPlayer) {
        super.initializeData(simulatorPlayer);

        if (simulatorPlayer.getPickaxe() != null) {
            gameObjectService.normalize(simulatorPlayer.getPickaxe());
        }
        if (simulatorPlayer.getUfo() != null) {
            gameObjectService.normalize(simulatorPlayer.getUfo());
        }

        incubatorService.initializeInitialSlots(simulatorPlayer);
        incubatorService.normalizeSlots(simulatorPlayer);
        autoGrowerService.initializeAutoGrowers(simulatorPlayer);
        oreService.initializeOres(simulatorPlayer);
        alienService.giveOfflineIncome(simulatorPlayer);
        oreRecyclingService.giveOfflineRecyclerOres(simulatorPlayer);
        eggHatchingService.giveOfflineEggGrow(simulatorPlayer);
        autoIncubatorService.giveOfflineEggGrow(simulatorPlayer);
        productionStatsService.warmUp(simulatorPlayer);
    }

    @Override
    public void initializePlayer(AlienSimulatorPlayer simulatorPlayer) {
        super.initializePlayer(simulatorPlayer);
        if (simulatorPlayer.hasPerk(JetpackDonateProcessor.DONATE_ID)) {
            simulatorPlayer.getPlayer().setAllowFlight(true);
        }

        if (ufoService.isInMiningWorld(simulatorPlayer)) {
            ufoService.spawnUfo(simulatorPlayer);
        }
    }

    @Override
    public void initializeMods(AlienSimulatorPlayer simulatorPlayer) {
        super.initializeMods(simulatorPlayer);
    }

    @Override
    public void destroy(AlienSimulatorPlayer simulatorPlayer) {
        super.destroy(simulatorPlayer);
        ufoService.despawnUfo(simulatorPlayer);
        // Non-blocking: the repository logs failures internally.
        productionStatsService.persist(simulatorPlayer);
        productionStatsService.evict(simulatorPlayer.getId());
    }

}
