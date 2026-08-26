package dev.matswuuu.simulator.alien.galacticboss.hydra;

import dev.matswuuu.simulator.alien.game.gun.GunService;
import dev.matswuuu.simulator.alien.galacticboss.GalacticBossArena;
import dev.matswuuu.simulator.alien.galacticboss.player.GalacticBossPlayer;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.UUID;

public class HydraEventListener implements Listener {

    private final GalacticBossArena arena;
    private final HydraService hydraService;
    private final GunService gunService;

    public HydraEventListener(GalacticBossArena arena,
                              HydraService hydraService,
                              GunService gunService) {
        this.arena = arena;
        this.hydraService = hydraService;
        this.gunService = gunService;
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        UUID entityId = event.getEntity().getUniqueId();
        if (!hydraService.isHydra(entityId) && !hydraService.isParasite(entityId)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.CUSTOM) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        UUID entityId = event.getEntity().getUniqueId();
        if (hydraService.isHydra(entityId)) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            hydraService.onHydraDeath();
        } else if (hydraService.isParasite(entityId)) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            hydraService.onParasiteDeath(entityId);
        }
    }

    @EventHandler
    public void onParasiteHitPlayer(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!hydraService.isParasite(event.getDamager().getUniqueId())) return;
        GalacticBossPlayer eventPlayer = player.getBungeePlayer();
        if (eventPlayer != null) {
            eventPlayer.addStatistic(AlienStatisticsKey.DAMAGE_RECEIVED, event.getFinalDamage());
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        event.getDrops().clear();
        event.setDroppedExp(0);
        hydraService.scheduleRespawn(event.getEntity());
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Location spawn = arena.getSpawnLocation();
        if (spawn != null) {
            event.setRespawnLocation(spawn.clone().add(0, 1, 0));
        }
        gunService.giveGun(event.getPlayer());
    }

}
