package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.game.entity.config.RespawnableEntityDefinition;
import dev.matswuuu.simulator.alien.game.entity.goal.AlienTargetGoal;
import dev.matswuuu.simulator.alien.game.entity.goal.HostileGoals;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionArena;
import dev.matswuuu.simulator.alien.starexpedition.config.StarExpeditionConfig;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayer;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import net.minecraft.server.v1_12_R1.EntityHuman;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.World;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Spawns the event's alien mobs from config and pays the players for killing them.
 *
 * <p>Distinct from the older {@code EntityService}, which spawns vanilla mobs and is currently
 * dead code. This one constructs the NMS mobs directly and steers them at the tower.
 *
 * <p>Mobs are never persisted: an unregistered {@code EntityZombie} subclass has no save id, so a
 * chunk save writes nothing. A chunk unload mid-round therefore loses the spawn bookkeeping. That
 * is accepted for a single arena round and recorded in the design spec as a known risk.
 */
public class AlienSpawnService {

    private final EventWorldService worldService;
    private final ConfigSupplier<EntityConfig> entityConfig;
    private final ConfigSupplier<StarExpeditionConfig> rewardConfig;
    private final StarExpeditionArena arena;
    private final Supplier<? extends EntityLiving> towerSupplier;

    private final List<SpawnedAlien> spawned = new ArrayList<>();
    private boolean initialised;

    /**
     * @param worldService  the event's worlds, whose map points are the configured spawn locations
     * @param entityConfig  supplies {@code simulator.event.starExpedition.entity}, the definitions
     *                      to spawn
     * @param rewardConfig  supplies {@code simulator.event.starExpedition}, the per-kill reward
     * @param arena         the arena this service spawns into. Read by {@link #tick()} to hold off
     *                      spawning until the round has actually started
     * @param towerSupplier supplies the tower the mobs march on, or {@code null} once it has
     *                      fallen. An NMS handle rather than the Bukkit entity
     *                      {@code TowerEntity} wraps, because {@link AlienTargetGoal} targets an
     *                      NMS {@code EntityLiving}
     */
    public AlienSpawnService(EventWorldService worldService,
                             ConfigSupplier<EntityConfig> entityConfig,
                             ConfigSupplier<StarExpeditionConfig> rewardConfig,
                             StarExpeditionArena arena,
                             Supplier<? extends EntityLiving> towerSupplier) {
        this.worldService = worldService;
        this.entityConfig = entityConfig;
        this.rewardConfig = rewardConfig;
        this.arena = arena;
        this.towerSupplier = towerSupplier;
    }

    /**
     * Translates a config definition into the tuning object the mob applies to itself.
     *
     * <p>Pure, and therefore unit tested: this is the seam where a YAML typo becomes a mob with
     * the wrong speed, and it is much cheaper to catch here than on a live server.
     *
     * @param definition the configured mob
     * @return the profile to apply
     */
    public static AlienMobProfile toProfile(RespawnableEntityDefinition definition) {
        return AlienMobProfile.builder()
                .displayName(definition.getDisplayName())
                .modelDisplay(definition.getModelDisplay())
                .maxHealth(definition.getMaxHealth())
                .damage(definition.getDamage())
                .movementSpeed(definition.getMovementSpeed())
                .followRange(definition.getFollowRange())
                .knockbackResistance(definition.getKnockbackResistance())
                .build();
    }

    /**
     * Spawns everything once, then keeps dead aliens respawning on their configured interval.
     */
    public void tick() {
        // Load-bearing, not defensive, and the reason is the module's unconditional registration:
        // this task is scheduled as soon as the module initialises, so without the guard
        // initialise() would run while the arena is still WAITING. That window is wider than it
        // looks: gameState is a field initialiser on EventArena, so WAITING covers everything from
        // module registration onwards, including the stretch before
        // EventLifecycleService#prepare() is ever called, not just the preparing countdown. The
        // tower has not spawned by then, getTowerNmsEntity() returns null, every alien's target
        // ladder falls through to nearest-player, and they hunt players who are still locked in
        // the arena.
        if (arena.getGameState() != GameState.STARTED) return;
        if (!initialised) {
            initialise();
            return;
        }
        tickRespawns();
    }

    private void initialise() {
        initialised = true;
        for (RespawnableEntityDefinition definition : entityConfig.get().getEntities()) {
            for (Location location : spawnLocations(definition)) {
                // One alien per configured spawn point, capped by the definition's probability
                // inside spawn(...). A spawn point whose roll loses its slot for the whole round,
                // because nothing is recorded for it.
                AbstractEntity alien = spawn(definition, location);
                if (alien != null) {
                    spawned.add(new SpawnedAlien(definition, location, alien));
                }
            }
        }
    }

    private List<Location> spawnLocations(RespawnableEntityDefinition definition) {
        List<Location> locations = new ArrayList<>();
        for (EventWorld eventWorld : worldService.getWorlds()) {
            eventWorld.getMap().getPoints(definition.getSpawnPoint())
                    .forEach(point -> locations.add(point.getAdjustedLocation()));
        }
        return locations;
    }

    /**
     * Builds one mob, steers it and puts it into the world.
     *
     * <p>Constructing is not spawning. A bare {@code new AlienBruiser(world)} exists only as a
     * Java object: it is in no chunk, in no tracker, and therefore in no client's view and in no
     * tick, so its {@code dead} flag never flips and it would block its own respawn slot forever.
     * {@code World.addEntity} is the call that makes it real, and it reads {@code locX/locZ} to
     * pick the chunk, so the position has to be set before it.
     *
     * <p>{@code setLocation} is enough to place the mob, and the collision box travels with it:
     * on diamondpaper 1.5.4 {@code Entity.setLocation} (bytecode offsets 0-203) delegates to
     * {@code Entity.setPosition} at offset 179, and that is the call which rebuilds the
     * {@code AxisAlignedBB} from the new coordinates and hands it to {@code setBoundingBox} at
     * offset 66. So although {@code EntityZombie}'s constructor leaves the box at the origin,
     * calling {@code setLocation} afterwards moves it. Do not "fix" this to
     * {@code setPositionRotation}: that method calls the same {@code setPosition}, so it moves the
     * box no more reliably, while dropping the chunk pre-load {@code setLocation} performs at
     * offset 175.
     *
     * @return the mob, or {@code null} when the definition's probability rolled it out or the
     * world refused it, in which case the caller records nothing and nothing later dereferences a
     * null alien. This method does not touch the {@code spawned} list, and must not: one of its
     * callers is {@link #tickRespawns()}, which iterates that very list, and appending to an
     * {@code ArrayList} mid-iteration raises {@code ConcurrentModificationException} and silently
     * doubles every respawned mob. Recording is the caller's job.
     */
    private AbstractEntity spawn(RespawnableEntityDefinition definition, Location location) {
        if (ThreadLocalRandom.current().nextDouble() >= definition.getProbability()) {
            return null;
        }

        // org.bukkit.World has no getHandle() in this fork (verified on diamondpaper-1.5.4), so the
        // handle has to come off the CraftBukkit implementation. CraftWorld is the only World the
        // server ever hands out.
        World world = ((CraftWorld) location.getWorld()).getHandle();

        AbstractEntity alien = definition.getMob().create(world);
        alien.applyProfile(toProfile(definition));
        if (!alien.targetSelector.b.isEmpty()) {
            // Only mobs that actually hunt should be redirected at the tower. EggThief installs no
            // target goals, and pointing it at the tower would turn a thief into an attacker.
            HostileGoals.installTowerTargeting(alien, towerSupplier::get);
        } else {
            logger(world).warning("Mob type " + definition.getMob() + " installs no target goals; "
                    + "leaving " + definition.getId() + " unsteered.");
        }
        alien.setDeathListener(this::onAlienDeath);

        alien.setLocation(location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
        // CUSTOM, not the default reason: World.addEntity refuses an EntityMonster outright when
        // doMobSpawning is off, and an arena must not inherit the survival world's spawn gamerule.
        if (!world.addEntity(alien, CreatureSpawnEvent.SpawnReason.CUSTOM)) {
            logger(world).warning("World refused the alien for " + definition.getId()
                    + "; its spawn point stays empty for this round.");
            return null;
        }

        return alien;
    }

    private void tickRespawns() {
        long now = System.currentTimeMillis();
        for (SpawnedAlien entry : spawned) {
            if (entry.alien.isAlive()) {
                continue;
            }
            long interval = entry.definition.getRespawnInterval().toMillis();
            if (interval < 0 || now < entry.nextSpawnTime) {
                continue;
            }
            AbstractEntity respawned = spawn(entry.definition, entry.location);
            // A lost roll leaves the slot on the dead mob rather than on null, so the next pass
            // sees a mob that is still not alive and the checks that read entry.alien stay safe.
            if (respawned != null) {
                entry.alien = respawned;
            }
            // Paced either way, so a definition whose probability keeps losing retries on its
            // interval instead of every tick.
            entry.nextSpawnTime = now + interval;
        }
    }

    private void onAlienDeath(AbstractEntity alien, EntityHuman killer) {
        if (killer == null) {
            return;
        }
        try {
            awardKill(killer);
        } catch (RuntimeException e) {
            // AbstractEntity.die() contains this callback too, but that containment is on the
            // callback, not on what the callback does: a throw here is still a failed award, and
            // it deserves the same report rather than passing unnoticed.
            logger(alien.world).log(Level.SEVERE, "Failed to award a star-expedition kill", e);
        }
    }

    private void awardKill(EntityHuman killer) {
        if (!(killer.getBukkitEntity() instanceof Player player)) {
            return;
        }
        StarExpeditionPlayer eventPlayer = player.<StarExpeditionPlayer>getBungeePlayer();
        if (eventPlayer == null) {
            return;
        }
        int points = rewardConfig.get().getPointsPerAlien();
        eventPlayer.setPoints(eventPlayer.getPoints() + points);
        eventPlayer.addStatistic(AlienStatisticsKey.KILLED_ALIENS, 1);
    }

    /**
     * @param id an entity UUID
     * @return whether this service spawned that entity, and therefore whether its death is ours
     */
    public boolean isSpawnedAlien(UUID id) {
        return spawned.stream().anyMatch(entry -> entry.alien.getUniqueID().equals(id));
    }

    /**
     * Removes every alien this service owns, alive or still playing out its death. Called when the
     * tower falls so nothing loiters during the results screen.
     */
    public void despawnAll() {
        for (SpawnedAlien entry : spawned) {
            // Entity.die(), not die(DamageSource): it is the hard removal CraftEntity.remove()
            // delegates to, so a despawn cannot pay out a kill, and it is a no-op on an alien that
            // is already gone. Deliberately unconditional, because isAlive() is !dead and a mob
            // playing out its death animation has not set that yet.
            entry.alien.die();
        }
        spawned.clear();
    }

    /**
     * @param world the NMS world the alien lives in
     * @return the server logger, reached from it. Every other log site in this module goes through
     *         the server logger rather than holding a logger of its own, so that a plugin warning
     *         lands in the same place, with the same filtering, as the server's own output. This
     *         matters here because the unsteered-mob warning is the only signal an operator gets
     *         that a config picked a mob type that cannot be steered.
     */
    private static Logger logger(World world) {
        return world.getServer().getLogger();
    }

    private static final class SpawnedAlien {

        private final RespawnableEntityDefinition definition;
        private final Location location;
        private AbstractEntity alien;
        private long nextSpawnTime;

        private SpawnedAlien(RespawnableEntityDefinition definition, Location location,
                             AbstractEntity alien) {
            this.definition = definition;
            this.location = location;
            this.alien = alien;
        }
    }
}
