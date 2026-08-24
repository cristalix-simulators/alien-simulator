package dev.matswuuu.simulator.alien.eggrescue;

import dev.matswuuu.simulator.alien.eggrescue.egg.EggEventListener;
import dev.matswuuu.simulator.alien.eggrescue.egg.EggService;
import dev.matswuuu.simulator.alien.eggrescue.player.EggRescuePlayerInitializer;
import dev.matswuuu.simulator.alien.game.entity.EntityService;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.InventoryHolder;
import ru.cristalix.core.event.EventContext;
import tools.jackson.databind.ObjectMapper;

public class EggRescueModule extends ArenaModule<EggRescueConfigModule, EggRescueArena> {

    private EntityService entityService;
    private EggService eggService;

    public EggRescueModule(EggRescueArena arena,
                           ObjectMapper objectMapper,
                           EggRescueConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new EggRescuePlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

    @Override
    public void preInit() {
        super.preInit();
        this.entityService = new EntityService(worldService, configModule.getEntityConfig());
        this.eggService = new EggService(worldService, configModule.getEggConfig());
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.subscribe(new EggEventListener(eggService));
        context.every(20L, _ -> entityService.tickRespawns());
        context.every(20L, _ -> eggService.tickRespawns());
    }

}
