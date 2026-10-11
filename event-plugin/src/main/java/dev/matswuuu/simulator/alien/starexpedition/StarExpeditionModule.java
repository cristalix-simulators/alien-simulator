package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.simulator.alien.game.entity.AlienSpawnService;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayerInitializer;
import dev.matswuuu.simulator.alien.starexpedition.tower.TowerEventListener;
import dev.matswuuu.simulator.alien.starexpedition.tower.TowerService;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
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
                towerService::getTower);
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
        context.subscribe(new TowerEventListener(towerService));
        context.every(20, _ -> {
            towerService.tick();
            alienSpawnService.tick();
        });
    }

    @Override
    public void destroy() {
        super.destroy();
        alienSpawnService.despawnAll();
    }

}
