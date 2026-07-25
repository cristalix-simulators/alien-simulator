package dev.matswuuu.simulator.alien.mine.ufo;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecycler;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.zone.WorldZone;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import gg.cristalix.wada.component.tycoonplate.data.TycoonPlate;
import gg.cristalix.wada.component.zone.data.Zone;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.BlockPosition;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;

import java.util.*;

@Slf4j
public class UfoService {

    private static final double MINING_REACH = 2.0;
    private static final double DEPOSIT_REACH = 3.0;

    private final Map<UUID, Location> depositLocations = new HashMap<>();
    private final OreService oreService;
    private final GameObjectService gameObjectService;

    public UfoService(OreService oreService,
                      GameObjectService gameObjectService) {
        this.oreService = oreService;
        this.gameObjectService = gameObjectService;
        cacheDepositLocations();
    }

    public void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            ServerUfo ufo = simulatorPlayer.getUfo();
            if (ufo == null) continue;
            tickUfo(simulatorPlayer, ufo);
        }
    }

    private void tickUfo(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        switch (serverUfo.getBehavior()) {
            case IDLE -> {
                log.info("[UFO] IDLE playerId={} entityPos={}", player.getId(), formatPos(serverUfo));
                findNearestOreAndTransitionToMining(player, serverUfo);
            }
            case MINING -> tickMining(player, serverUfo);
            case RETURNING -> tickReturning(player, serverUfo);
        }
    }

    private void cacheDepositLocations() {
        var plates = Wada.get().getTycoonPlateManager().getTycoonPlatesById().values();
        for (TycoonPlate plate : plates) {
            if (!plate.getMetadata(OreService.INPUT_ZONE, false)) continue;

            Location location = plate.getLocation();
            depositLocations.put(location.getWorld().getUID(), location);
            log.info("Added UFO deposit location: {}", location);
        }
    }

    private Location getDepositLocation(AlienSimulatorPlayer player) {
        SimulatorWorld simulatorWorld = player.getCurrentWorld();
        BaseWorld map = simulatorWorld.getMap();
        World world = map.getWorld();
        return depositLocations.get(world.getUID());
    }

    private void findNearestOreAndTransitionToMining(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        Optional<Ore> nearest = findNearestOre(player, serverUfo);
        log.info("[UFO] findNearestOre result={} oreCount={}", nearest.isPresent(), player.getOres().size());
        nearest.ifPresent(nearestOre -> {
            serverUfo.setBehavior(UfoBehavior.MINING);
            serverUfo.setTargetOre(nearestOre);
            Location oreLoc = getOreLocation(nearestOre);
            log.info("[UFO] -> MINING targetOre={} orePos={}", nearestOre.hashCode(), oreLoc != null ? formatLoc(oreLoc) : "null");
        });
    }

    private void tickMining(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        Ore ore = serverUfo.getTargetOre();

        EntityUfo entity = serverUfo.getEntity();
        if (entity == null || !entity.isAlive()) {
            despawnUfo(player);
            return;
        }

        if (ore == null) {
            log.info("[UFO] MINING null target, searching... pos={}", formatPos(serverUfo));
            findNearestOre(player, serverUfo).ifPresent(serverUfo::setTargetOre);
            return;
        }

        Location oreLocation = getOreLocation(ore);
        if (oreLocation == null) {
            log.info("[UFO] MINING ore location null, clearing target");
            serverUfo.setTargetOre(null);
            return;
        }

        boolean withinReach = entity.isWithinDistance(oreLocation, MINING_REACH);
        if (withinReach) {
            entity.stopNavigation();
            long now = System.currentTimeMillis();
            if (now >= serverUfo.getNextMineTime()) {
                log.info("[UFO] MINING mining ore={} pos={} bagCount={}/{}",
                        ore.hashCode(), formatLoc(oreLocation), serverUfo.getBagCount(), serverUfo.getBagCapacity());
                mineOre(player, serverUfo, ore);
                serverUfo.setNextMineTime(now + serverUfo.getMiningSpeed().toMillis());
            }

            if (serverUfo.isBagFull()) {
                log.info("[UFO] MINING bag full -> RETURNING");
                serverUfo.setBehavior(UfoBehavior.RETURNING);
                serverUfo.setTargetOre(null);
                return;
            }

            findNearestOre(player, serverUfo).ifPresent(serverUfo::setTargetOre);
        } else {
            log.info("[UFO] MINING navigating to ore={} dist={} pos={} -> {}",
                    ore.hashCode(),
                    String.format("%.1f", Math.sqrt(entity.getBukkitEntity().getLocation().distanceSquared(oreLocation))),
                    formatPos(serverUfo), formatLoc(oreLocation));
            entity.navigateTo(oreLocation, serverUfo.getMovementSpeed());
        }
    }

    private void tickReturning(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        EntityUfo entity = serverUfo.getEntity();
        if (entity == null || !entity.isAlive()) {
            despawnUfo(player);
            return;
        }

        Location depositLocation = getDepositLocation(player);
        if (depositLocation == null) {
            log.info("[UFO] RETURNING deposit location null -> IDLE");
            serverUfo.setBehavior(UfoBehavior.IDLE);
            return;
        }

        if (entity.isWithinDistance(depositLocation, DEPOSIT_REACH)) {
            entity.stopNavigation();
            log.info("[UFO] RETURNING depositing bagCount={}", serverUfo.getBagCount());
            depositBag(player, serverUfo);
            serverUfo.setBehavior(UfoBehavior.IDLE);
        } else {
            log.info("[UFO] RETURNING navigating to deposit dist={} pos={} -> {}",
                    String.format("%.1f", Math.sqrt(entity.getBukkitEntity().getLocation().distanceSquared(depositLocation))),
                    formatPos(serverUfo), formatLoc(depositLocation));
            entity.navigateTo(depositLocation, serverUfo.getMovementSpeed());
        }
    }

    private Optional<Ore> findNearestOre(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        EntityUfo entity = serverUfo.getEntity();
        if (entity == null) return Optional.empty();

        Location entityLoc = entity.getBukkitEntity().getLocation();
        long now = System.currentTimeMillis();

        return player.getOres().stream()
                .filter(ore -> ore.getNextRespawnTime() <= now)
                .filter(ore -> ore.getCurrentBlockData() != null)
                .min(Comparator.comparingDouble(ore -> {
                    Location oreLoc = getOreLocation(ore);
                    if (oreLoc == null) return Double.MAX_VALUE;
                    return entityLoc.distanceSquared(oreLoc);
                }));
    }

    private Location getOreLocation(Ore ore) {
        if (ore.getCurrentBlockData() == null) return null;
        UUID worldId = ore.getWorldId();
        World world = Bukkit.getWorld(worldId);
        if (world == null) return null;

        CustomBlockData blockData = ore.getCurrentBlockData();
        return new Location(world, blockData.getX(), blockData.getY(), blockData.getZ());
    }

    private void mineOre(AlienSimulatorPlayer player, ServerUfo serverUfo, Ore targetOre) {
        OrePickaxe pickaxe = player.getPickaxe();
        Set<Ore> oresToMine;

        if (pickaxe != null && targetOre.getCurrentBlockData() != null) {
            oresToMine = findOresInRadius(player, targetOre, pickaxe.getRadius());
        } else {
            oresToMine = Set.of(targetOre);
        }

        oreService.breakOres(player, oresToMine);

        for (Ore ore : oresToMine) {
            ore.getLoot().forEach((name, amount) -> {
                RawOreItem item = serverUfo.getBag().get(name);
                if (item == null) {
                    item = gameObjectService.create(name);
                    serverUfo.getBag().put(name, item);
                }
                item.getAmount().add(amount);
            });
        }
    }

    private Set<Ore> findOresInRadius(AlienSimulatorPlayer player, Ore targetOre, int radius) {
        String worldId = player.getCurrentWorld().getId();
        CustomBlockData blockData = targetOre.getCurrentBlockData();
        Set<Ore> ores = new HashSet<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPosition pos = new BlockPosition(
                        blockData.getX() + x, blockData.getY(), blockData.getZ() + z);
                player.getOre(worldId, WorldUtils.getBlockKey(pos)).ifPresent(ores::add);
            }
        }
        return ores;
    }

    private void depositBag(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        if (serverUfo.getBag().isEmpty()) return;

        OreRecycler recycler = player.getOreRecycler();
        for (RawOreItem rawOre : serverUfo.getBag().values()) {
            recycler.addInputOre(rawOre);
        }

        log.info("UFO deposited ores. playerId={}, itemCount={}",
                player.getId(), serverUfo.getBagCount());

        serverUfo.getBag().clear();
    }

    public void spawnUfo(AlienSimulatorPlayer simulatorPlayer) {
        ServerUfo ufo = simulatorPlayer.getUfo();
        if (ufo == null) return;
        if (ufo.getEntity() != null) return;

        Location spawnLocation = getDepositLocation(simulatorPlayer);
        if (spawnLocation == null) return;

        CraftWorld craftWorld = (CraftWorld) spawnLocation.getWorld();
        EntityUfo entity = new EntityUfo(craftWorld.getHandle());
        entity.setPosition(spawnLocation.getX(), spawnLocation.getY(), spawnLocation.getZ());
        craftWorld.addEntity(entity, CreatureSpawnEvent.SpawnReason.CUSTOM);
        ModelDisplayUtils.applyModel(entity, (EntityModelDisplay) ufo.getModelDisplay());

        ufo.setEntity(entity);

        log.info("UFO spawned for player {}", simulatorPlayer.getId());
    }

    public void despawnUfo(AlienSimulatorPlayer simulatorPlayer) {
        ServerUfo ufo = simulatorPlayer.getUfo();
        if (ufo == null) return;
        if (ufo.getEntity() == null) return;

        EntityUfo entity = ufo.getEntity();
        ufo.setEntity(null);
        if (entity.isAlive()) {
            entity.die();
        }

        log.info("UFO despawned for player {}", simulatorPlayer.getId());
    }

    public boolean isInMiningWorld(AlienSimulatorPlayer player) {
        SimulatorWorld world = player.getCurrentWorld();
        if (world == null) return false;
        BaseWorld map = world.getMap();
        return !map.getPoints(OreService.ORE_POINT).isEmpty();
    }

    private String formatPos(ServerUfo serverUfo) {
        EntityUfo entity = serverUfo.getEntity();
        if (entity == null) return "no-entity";
        return String.format("(%.1f, %.1f, %.1f)", entity.locX, entity.locY, entity.locZ);
    }

    private String formatLoc(Location loc) {
        return String.format("(%.1f, %.1f, %.1f) [%s]", loc.getX(), loc.getY(), loc.getZ(), loc.getWorld().getName());
    }

}
