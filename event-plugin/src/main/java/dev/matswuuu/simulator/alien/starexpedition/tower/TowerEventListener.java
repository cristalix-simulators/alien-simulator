package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SlimeSplitEvent;

import java.util.UUID;

/**
 * Decides what may hurt the tower, and notices when it dies.
 *
 * <p>The damage rule is a single allow-list: only a mob's melee attack lands. That simultaneously
 * stops players (melee and any weapon), suffocation, fall damage, fire, lava and void, so the
 * objective cannot be cheeseable by anything other than doing the actual job.
 */
public class TowerEventListener implements Listener {

    private final TowerService towerService;

    public TowerEventListener(TowerService towerService) {
        this.towerService = towerService;
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!towerService.isTower(event.getEntity().getUniqueId())) {
            return;
        }
        if (!isAlienMelee(event)) {
            event.setCancelled(true);
        }
    }

    /**
     * {@code ENTITY_ATTACK} carries the attacker, so the damager can be checked rather than trusted.
     */
    private boolean isAlienMelee(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !(event instanceof EntityDamageByEntityEvent byEntity)) {
            return false;
        }
        Entity damager = byEntity.getDamager();
        return isAlien(damager);
    }

    /**
     * The damager is the mob's Bukkit handle; the NMS mob behind it is an {@link AbstractEntity},
     * which is the only thing that may hurt the tower.
     *
     * <p>{@code CraftEntity#getHandle()} is the only route from a Bukkit entity to the NMS one, and
     * it lives on the CraftBukkit class rather than on the Bukkit interface, so the handle has to be
     * resolved through an {@code instanceof} pattern rather than called straight off the damager. The
     * pattern also means a non-CraftBukkit implementation cannot make this throw.
     */
    private boolean isAlien(Entity damager) {
        if (!(damager instanceof org.bukkit.entity.LivingEntity living)) {
            return false;
        }
        return living instanceof CraftEntity craft && craft.getHandle() instanceof AbstractEntity;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        if (!towerService.isTower(id)) {
            return;
        }
        // A magma cube that dies normally bursts into 2-4 smaller cubes. A tower doing that on its
        // way down is both ugly and confusing, and the children would inherit nothing useful. The
        // split announces itself as SlimeSplitEvent rather than happening quietly inside the death,
        // so onSlimeSplit below, not this handler, is what actually stops it.
        event.getDrops().clear();
        event.setDroppedExp(0);
        towerService.onTowerDeath();
    }

    /**
     * Cancels the tower's split at the only supported hook.
     *
     * <p>{@code EntitySlime.die()} spawns 2-4 children of half the size whenever
     * {@code size > 1 && health <= 0}, and {@code EntityMagmaCube} overrides only {@code setSize}, so
     * the tower inherits it. This is not merely a backstop for the death path: in this fork
     * {@code CraftEntity#remove()} calls {@code Entity#die()}, so the tower's own teardown in
     * {@link TowerService#onTowerDeath()} and {@link TowerService#shutdown()} drives the very same
     * split. Cancelling the event is what stops it; the alternative would be reaching into NMS.
     */
    @EventHandler
    public void onSlimeSplit(SlimeSplitEvent event) {
        if (towerService.isTower(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }
}