package dev.matswuuu.simulator.alien.mine.ufo;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.OreCalculator;
import dev.matswuuu.simulator.alien.mine.OreService;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecycler;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.world.BaseWorld;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.tycoonplate.data.TycoonPlate;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.BlockPosition;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

@Slf4j
public class UfoService {

    private static final double MINING_REACH = 3;
    private static final double DEPOSIT_REACH = 1;
    private static final double ANCHOR_MAX_DISTANCE = 4;

    private final Map<UUID, Location> depositLocations = new HashMap<>();
    private final Map<UUID, AnchorCache> anchorCaches = new HashMap<>();
    private final OreService oreService;
    private final GameObjectService gameObjectService;

    private record AnchorCache(Location target, Location anchor) {
    }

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
            case IDLE -> findNearestOreAndTransitionToMining(player, serverUfo);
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
        }
    }

    private Location getDepositLocation(AlienSimulatorPlayer player) {
        SimulatorWorld simulatorWorld = player.getCurrentWorld();
        BaseWorld map = simulatorWorld.getMap();
        World world = map.getWorld();
        return depositLocations.get(world.getUID());
    }

    private void findNearestOreAndTransitionToMining(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        findNearestOre(player, serverUfo).ifPresent(nearestOre -> {
            serverUfo.setBehavior(UfoBehavior.MINING);
            serverUfo.setTargetOre(nearestOre);
        });
    }

    private void tickMining(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        Ore ore = serverUfo.getTargetOre();

        UfoEntity entity = serverUfo.getEntity();
        if (entity == null || !entity.isSpawned()) {
            despawnUfo(player);
            return;
        }

        if (ore == null) {
            findNearestOre(player, serverUfo).ifPresent(serverUfo::setTargetOre);
            return;
        }

        Location oreLocation = getOreLocation(ore);
        if (oreLocation == null) {
            serverUfo.setTargetOre(null);
            return;
        }

        boolean withinReach = entity.isWithinDistance(oreLocation, MINING_REACH);
        if (withinReach) {
            entity.stopNavigation();
            long now = System.currentTimeMillis();
            if (now >= serverUfo.getNextMineTime()) {
                mineOre(player, serverUfo, ore);
                serverUfo.setNextMineTime(now + serverUfo.getMiningSpeed().toMillis());

                if (serverUfo.isBagFull()) {
                    serverUfo.setBehavior(UfoBehavior.RETURNING);
                    serverUfo.setTargetOre(null);
                    return;
                }

                findNearestOre(player, serverUfo).ifPresent(serverUfo::setTargetOre);
            }
        } else {
            entity.navigateTo(findNearbyAir(player.getId(), oreLocation), serverUfo.getMovementSpeed());
        }
    }

    private void tickReturning(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        UfoEntity entity = serverUfo.getEntity();
        if (entity == null || !entity.isSpawned()) {
            despawnUfo(player);
            return;
        }

        Location depositLocation = getDepositLocation(player);
        if (depositLocation == null) {
            serverUfo.setBehavior(UfoBehavior.IDLE);
            return;
        }

        if (entity.isWithinDistance(depositLocation, DEPOSIT_REACH)) {
            entity.stopNavigation();
            depositBag(player, serverUfo);
            serverUfo.setBehavior(UfoBehavior.IDLE);
        } else {
            entity.navigateTo(findNearbyAir(player.getId(), depositLocation), serverUfo.getMovementSpeed());
        }
    }

    private Optional<Ore> findNearestOre(AlienSimulatorPlayer player, ServerUfo serverUfo) {
        UfoEntity entity = serverUfo.getEntity();
        if (entity == null) return Optional.empty();

        Location entityLoc = entity.getLocation();
        World world = entityLoc.getWorld();
        if (world == null) return Optional.empty();

        return player.streamOres()
                .filter(ore -> !ore.isMined())
                .filter(ore -> ore.getCurrentBlockData() != null)
                .filter(ore -> world.getUID().equals(ore.getWorldId()))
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

    /**
     * Memoized {@link #findNearbyAir(Location)} keyed by player. The anchor only depends on the
     * target's block position, so re-evaluating the 125-block search every tick while the UFO
     * walks toward an unchanged target is pure waste.
     */
    private Location findNearbyAir(UUID playerId, Location target) {
        AnchorCache cache = anchorCaches.get(playerId);
        if (cache != null && cache.target().equals(target)) {
            return cache.anchor().clone();
        }

        Location anchor = findNearbyAir(target);
        anchorCaches.put(playerId, new AnchorCache(target, anchor));
        return anchor.clone();
    }

    /**
     * Finds the closest live-air block around the target so the UFO anchors
     * just near it instead of forcing a position directly overhead. Falls back
     * to climbing the target's column when nothing qualifies nearby.
     */
    private Location findNearbyAir(Location target) {
        World world = target.getWorld();
        double maxHeight = world == null ? target.getY() : world.getMaxHeight();
        int baseX = target.getBlockX();
        int baseY = target.getBlockY();
        int baseZ = target.getBlockZ();

        Location best = null;
        double bestDistanceSq = ANCHOR_MAX_DISTANCE * ANCHOR_MAX_DISTANCE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    int x = baseX + dx;
                    int y = baseY + dy;
                    int z = baseZ + dz;
                    if (y >= maxHeight) {
                        continue;
                    }
                    Location candidate = new Location(world, x, y, z);
                    if (candidate.getBlock().getType().isSolid()) {
                        continue;
                    }
                    double dxs = x - target.getX();
                    double dys = y - target.getY();
                    double dzs = z - target.getZ();
                    double distanceSq = dxs * dxs + dys * dys + dzs * dzs;
                    if (distanceSq < bestDistanceSq) {
                        best = candidate;
                        bestDistanceSq = distanceSq;
                    }
                }
            }
        }
        return best != null ? best : climbColumn(target, maxHeight);
    }

    private Location climbColumn(Location target, double maxHeight) {
        Location hover = target.clone().add(0, 1, 0);
        while (hover.getY() < maxHeight && hover.getBlock().getType().isSolid()) {
            hover.add(0, 1, 0);
        }
        return hover;
    }

    private void mineOre(AlienSimulatorPlayer simulatorPlayer,
                         ServerUfo serverUfo,
                         Ore targetOre) {
        OrePickaxe pickaxe = simulatorPlayer.getPickaxe();
        Set<Ore> oresToMine;

        if (pickaxe != null && targetOre.getCurrentBlockData() != null) {
            oresToMine = findOresInRadius(simulatorPlayer, targetOre, pickaxe.getRadius());
        } else {
            oresToMine = Set.of(targetOre);
        }

        // Read back what was really broken rather than crediting oresToMine: the radius of a pickaxe
        // is wider than the space between ore points, so it regularly returns blocks that are already
        // waiting to respawn, and those are the ones the player must not be paid for twice.
        Set<Ore> mined = oreService.breakOres(simulatorPlayer, oresToMine);
        oreService.creditMinedOres(simulatorPlayer, mined.size());

        for (Ore ore : mined) {
            ore.getLoot().forEach((name, amount) -> {
                RawOreItem item = serverUfo.getBag().get(name);
                if (item == null) {
                    item = gameObjectService.create(name);
                    serverUfo.getBag().put(name, item);
                }

                item.setQuantity(item.getQuantity().add(oreService.calculateOreCount(simulatorPlayer, amount)));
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

        UfoEntity entity = new UfoEntity(
                FakeEntityAPI.getInstance(),
                findNearbyAir(spawnLocation),
                (EntityModelDisplay) ufo.getModelDisplay()
        );
        entity.setDimensions(ufo.getWidth(), ufo.getHeight());
        entity.setOwner(simulatorPlayer.getPlayer());
        entity.spawn();

        ufo.setEntity(entity);
    }

    public void despawnUfo(AlienSimulatorPlayer simulatorPlayer) {
        ServerUfo ufo = simulatorPlayer.getUfo();
        if (ufo == null) return;
        if (ufo.getEntity() == null) return;

        UfoEntity entity = ufo.getEntity();
        ufo.setEntity(null);
        if (entity.isSpawned()) {
            entity.remove();
        }
    }

    public boolean isInMiningWorld(AlienSimulatorPlayer player) {
        SimulatorWorld world = player.getCurrentWorld();
        if (world == null) return false;
        BaseWorld map = world.getMap();
        return !map.getPoints(OreService.ORE_POINT).isEmpty();
    }

}
