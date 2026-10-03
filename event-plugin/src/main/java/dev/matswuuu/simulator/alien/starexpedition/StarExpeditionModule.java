package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.simulator.alien.game.entity.AlienSpawnService;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayerInitializer;
import dev.matswuuu.simulator.alien.starexpedition.tower.TowerEventListener;
import dev.matswuuu.simulator.alien.starexpedition.tower.TowerService;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import ru.cristalix.core.event.EventContext;
import tools.jackson.databind.ObjectMapper;

public class StarExpeditionModule extends ArenaModule<StarExpeditionConfigModule, StarExpeditionArena> {

    private AlienSpawnService alienSpawnService;
    private TowerService towerService;

    public StarExpeditionModule(StarExpeditionArena arena,
                                ObjectMapper objectMapper,
                                StarExpeditionConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new StarExpeditionPlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

    @Override
    public void preInit() {
        super.preInit();
        this.towerService = new TowerService(
                arena,
                worldService,
                lifecycleService,
                configModule.getTowerConfig(),
                // The tower is constructed first because the spawn service below reads it back
                // through this ref, and the ref is a lambda over the field rather than a direct
                // reference. Null-guarded because the tower can report its own death during a tick
                // that runs before the spawn service exists.
                () -> {
                    if (alienSpawnService != null) {
                        alienSpawnService.despawnAll();
                    }
                });
        this.alienSpawnService = new AlienSpawnService(
                worldService,
                configModule.getEntityConfig(),
                configModule.getStarExpeditionConfig(),
                arena,
                // NMS, not Bukkit: AlienTargetGoal targets a net.minecraft EntityLiving, and
                // TowerService.getTowerEntity() is the org.bukkit LivingEntity the death listener
                // uses. Both return null before the tower spawns, which is what the goal expects.
                towerService::getTowerNmsEntity);
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new TowerEventListener(towerService));
        // The 1 below is ONE TICK, i.e. 20 Hz — not one second. EventContext#every(long, Consumer)
        // forwards its delay straight to BukkitRunnable#runTaskTimer(Plugin, long, long), and the
        // Bukkit scheduler denominates both arguments in 50 ms ticks, so this task fires 20 times a
        // second. TowerService depends on that: its currentTick counts one per call, and the spawn
        // and invulnerability windows convert with Duration#toMillis() / 50, which is only correct
        // while one call is one tick. Changing this number rescales every tower duration by the
        // same factor, silently — a 30 s arrival becomes 1.5 s at every(20L) and 600 s at
        // every(1L / 1000). Leave it at 1.
        context.every(1L, _ -> {
            // Order is load-bearing: the tower must exist before the first alien, so that the
            // aliens spawn with a target to walk at and never waste a round standing still.
            towerService.tick();
            alienSpawnService.tick();
        });
    }

    @Override
    public void destroy() {
        super.destroy();
        if (alienSpawnService != null) {
            alienSpawnService.despawnAll();
        }
        if (towerService != null) {
            towerService.shutdown();
        }
    }

}
