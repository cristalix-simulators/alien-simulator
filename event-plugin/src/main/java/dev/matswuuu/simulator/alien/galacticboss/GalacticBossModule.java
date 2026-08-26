package dev.matswuuu.simulator.alien.galacticboss;

import dev.matswuuu.simulator.alien.game.gun.GunEventListener;
import dev.matswuuu.simulator.alien.game.gun.GunService;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraEventListener;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import dev.matswuuu.simulator.alien.galacticboss.player.GalacticBossPlayerInitializer;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import ru.cristalix.core.event.EventContext;
import tools.jackson.databind.ObjectMapper;

public class GalacticBossModule extends ArenaModule<GalacticBossConfigModule, GalacticBossArena> {

    private GunService gunService;
    private HydraService hydraService;

    public GalacticBossModule(GalacticBossArena arena,
                              ObjectMapper objectMapper,
                              GalacticBossConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new GalacticBossPlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

    @Override
    public void preInit() {
        super.preInit();
        this.gunService = new GunService(messageService, configModule.getGunConfig(), configModule.getGalacticBossConfig());
        this.hydraService = new HydraService(arena, worldService, lifecycleService, configModule.getHydraConfig());
        gunService.setEntityHitHandler(hydraService::handleGunHit);
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new GunEventListener(gunService));
        context.subscribe(new HydraEventListener(arena, hydraService, gunService));
        context.every(1L, _ -> hydraService.tick());
    }

    @Override
    public void destroy() {
        super.destroy();
        if (hydraService != null) {
            hydraService.shutdown();
        }
    }

}
