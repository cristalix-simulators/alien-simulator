package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.simulator.alien.game.entity.EntityService;
import dev.matswuuu.simulator.alien.meteorshower.ore.OreEventListener;
import dev.matswuuu.simulator.alien.meteorshower.ore.OreService;
import dev.matswuuu.simulator.alien.meteorshower.player.MeteorShowerPlayerInitializer;
import dev.matswuuu.simulator.alien.mine.config.OreFactory;
import dev.matswuuu.simulator.alien.mine.config.pickaxe.OrePickaxeFactory;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import ru.cristalix.core.event.EventContext;
import tools.jackson.databind.ObjectMapper;

public class MeteorShowerModule extends ArenaModule<MeteorShowerConfigModule, MeteorShowerArena> {

    private OreService oreService;
    private EntityService entityService;

    public MeteorShowerModule(MeteorShowerArena arena,
                              ObjectMapper objectMapper,
                              MeteorShowerConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new MeteorShowerPlayerInitializer(
                worldService,
                visualObjectService,
                gameObjectService,
                configModule.getEventOreConfig()
        );
    }

    @Override
    public void preInit() {
        super.preInit();

        gameObjectService.registerConfig(configModule.getOreConfig());
        gameObjectService.registerFactory(new OrePickaxeFactory());

        this.oreService = new OreService(worldService, configModule.getEventOreConfig());
        this.entityService = new EntityService(worldService, configModule.getEntityConfig());
    }

    @Override
    protected void registerEventListeners() {
        super.registerEventListeners();
        EventContext context = arena.getContext();
        context.cancel(InventoryClickEvent.class);
        context.cancel(InventoryDragEvent.class);
        context.cancel(InventoryMoveItemEvent.class);
        context.cancel(InventoryPickupItemEvent.class);
        context.cancel(PlayerDropItemEvent.class);
        context.filter(EntityDamageEvent.class, event -> event.getCause() != EntityDamageEvent.DamageCause.FALL);
        context.subscribe(new OreEventListener(oreService));
        context.every(20L, _ -> oreService.tickRespawns());
        context.every(20L, _ -> entityService.tickRespawns());
    }

}
