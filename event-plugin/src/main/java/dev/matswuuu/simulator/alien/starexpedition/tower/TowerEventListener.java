package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.simulator.alien.game.entity.AbstractEntity;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SlimeSplitEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.util.UUID;

/**
 * Decides what may hurt the tower, and notices when it dies.
 *
 * <p>The damage rule is a single allow-list with two accepted shapes: an alien mob's melee hit, or
 * an alien mob's projectile. Everything else is cancelled — players (melee, arrows, thrown items,
 * any weapon) and the environment (suffocation, fall, fire, lava, void) alike — so the tower can
 * only be hurt by aliens actually reaching it.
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
        if (!isAlienMelee(event) && !isAlienProjectile(event)) {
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
     * The Ifrit's only attack is a fireball, so a melee-only gate disabled one of the five mob types
     * outright. Its fireballs arrive as {@code PROJECTILE}, not {@code ENTITY_ATTACK}: they hurt
     * through {@code DamageSource#causeFireballDamage}, which is an indirect source, and CraftBukkit
     * maps an indirect source whose proximate entity is a Bukkit {@link Projectile} onto
     * {@code PROJECTILE} while handing the event that projectile as the damager.
     *
     * <p>Resolving the shooter is the security boundary of this widening, not a convenience. The
     * damager is the fireball itself, which is a {@link Projectile} no matter who threw it, so
     * testing the cause alone would also admit every arrow, egg and snowball a player throws — the
     * exact cheese this gate exists to prevent. The shooter is the only part of such an event that
     * names an attacker, so this check must not be relaxed to "any projectile". A player-fired arrow
     * carries the player as its shooter, whose handle is an {@code EntityHuman} rather than an
     * {@link AbstractEntity}, and a projectile with no shooter at all has {@code null} here: both are
     * rejected, and only an {@link AbstractEntity} passes.
     */
    private boolean isAlienProjectile(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.PROJECTILE
                || !(event instanceof EntityDamageByEntityEvent byEntity)
                || !(byEntity.getDamager() instanceof Projectile projectile)) {
            return false;
        }
        ProjectileSource shooter = projectile.getShooter();
        return shooter instanceof Entity attacker && isAlien(attacker);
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
        // split is announced after this handler has run, so it cannot be suppressed here at all —
        // see onSlimeSplit, which is what actually stops it.
        event.getDrops().clear();
        event.setDroppedExp(0);
        towerService.onTowerDeath();
    }

    /**
     * Cancels the tower's split at the only supported hook.
     *
     * <p>{@code EntitySlime.die()} spawns 2-4 children of half the size whenever
     * {@code size > 1 && health <= 0}, and {@code EntityMagmaCube} overrides only {@code setSize}, so
     * the tower inherits it. This is load-bearing in the ordinary death path rather than a backstop
     * for a hypothetical later split: CraftBukkit fires {@link SlimeSplitEvent} after
     * {@link EntityDeathEvent} has been dispatched, by which point
     * {@link TowerService#onTowerDeath()} has already run, so it is this handler that stops the
     * tower's corpse from bursting into four cubes as it falls.
     *
     * <p>It also covers {@link TowerService#shutdown()}, which tears a still-living tower down when
     * the round ends: in this fork {@code CraftEntity#remove()} delegates to {@code Entity#die()},
     * so {@link TowerEntity#remove()} — called from both {@code onTowerDeath()} and {@code
     * shutdown()} — reaches {@code EntitySlime.die()} itself. Cancelling the event is the whole
     * mechanism; the alternative would be reaching into NMS.
     */
    @EventHandler
    public void onSlimeSplit(SlimeSplitEvent event) {
        if (towerService.isTower(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
