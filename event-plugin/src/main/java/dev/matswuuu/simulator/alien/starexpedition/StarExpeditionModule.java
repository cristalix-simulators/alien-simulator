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
                // The tower goes first because the spawn service's last argument below binds
                // this field eagerly: towerService::getTowerNmsEntity captures its receiver at
                // construction, not at call time. The other direction is the reverse — this ref is
                // a lambda over the field, so it is read lazily — which is why the null check is
                // belt-and-braces rather than load-bearing. TowerService's constructor only assigns
                // fields, and onTowerDeath() is reachable only from its own tick() and from
                // TowerEventListener, both of which are registered after preInit() has returned.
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
        // while one call is one tick. Carry that arithmetic to its end: every tick-denominated
        // window therefore lasts (configured duration × this period) seconds, so the number below
        // scales every spawn and invulnerability window in TowerConfig at once. Both halves of that
        // identity fail silently, in opposite directions: reading the 1 as seconds gives
        // every(20L), which stretches a 30 s arrival to 600 s, while dividing the tick conversion
        // by 1000 instead of 50 collapses that same arrival to 1.5 s. Leave it at 1. And 0 is not a
        // distinct spelling of "every tick": CraftScheduler#runTaskTimer coerces a period of 0
        // to 1, so every(0L, ...) is this same task at this same rate.
        context.every(1L, _ -> {
            // Tower first, so the very first spawn pass already has a target to hand the goal.
            // Reversing the two would still work — installTowerTargeting takes the tower supplier
            // lazily, so the goal recovers on its next evaluation — but the aliens would spend a
            // tick with no target at all. The guarantee here is "has a target from the first pass",
            // not "this order is required".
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
