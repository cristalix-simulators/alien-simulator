package dev.matswuuu.simulator.alien.eggrescue.egg;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.eggrescue.config.EggConfig;
import dev.matswuuu.simulator.alien.eggrescue.config.EggDefinition;
import dev.matswuuu.simulator.alien.eggrescue.player.EggRescuePlayer;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.patharrow.data.PathArrow;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import gg.cristalix.wada.component.zone.data.Zone;
import gg.cristalix.wada.common.world.collision.data.CollisionState;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;

import java.util.*;

public class EggService {

    private static final String EGG_POINT = "egg";
    private static final String EGG_INPUT_METADATA = "eggInput";

    private final Map<Long, Egg> eggs = new Long2ObjectOpenHashMap<>();
    private final List<Zone> eggInputZones = new ArrayList<>();
    private final EventWorldService worldService;
    private final ConfigSupplier<EggConfig> eggConfig;

    public EggService(EventWorldService worldService,
                      ConfigSupplier<EggConfig> eggConfig) {
        this.worldService = worldService;
        this.eggConfig = eggConfig;
        spawnAll();
        initEggInputZones();
    }

    private void spawnAll() {
        var eggPicker = new WeightedRandomPicker<>(eggConfig.get().getEggs(), EggDefinition::getProbability);
        worldService.getWorlds().stream()
                .map(EventWorld::getMap)
                .flatMap(map -> map.getPoints(EGG_POINT).stream())
                .forEach(point -> spawnEgg(point.getLocation(), eggPicker.pick()));
    }

    private void spawnEgg(Location location, EggDefinition definition) {
        Block block = location.getBlock();
        ArmorStand armorStand = placeEgg(location, definition);

        long blockKey = block.getBlockKey();
        UUID worldId = block.getWorld().getUID();
        Egg egg = new Egg(blockKey, worldId);
        egg.setDefinition(definition);
        egg.setArmorStand(armorStand);
        eggs.put(blockKey, egg);
    }

    private ArmorStand placeEgg(Location location, EggDefinition definition) {
        location.getBlock().setType(Material.BARRIER);

        ArmorStand armorStand = location.getWorld().spawn(location, ArmorStand.class, stand -> {
            stand.setGravity(false);
            stand.setVisible(false);
            stand.setCanTick(false);
            stand.setCanMove(false);
            stand.setSmall(true);
            stand.setInvulnerable(true);
            stand.setMarker(true);
        });

        ModelDisplayUtils.applyModel(armorStand, definition.getModelDisplay());
        return armorStand;
    }

    public Optional<Egg> getEgg(Block block) {
        return Optional.ofNullable(eggs.get(block.getBlockKey()));
    }

    public void removeEgg(Block block) {
        block.setType(Material.AIR);
        long blockKey = block.getBlockKey();
        Egg egg = eggs.remove(blockKey);
        if (egg != null) {
            ArmorStand armorStand = egg.getArmorStand();
            if (armorStand.isValid() && !armorStand.isDead()) {
                armorStand.remove();
            }
        }
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();
        for (Egg egg : eggs.values()) {
            if (now >= egg.getNextRespawn()) {
                respawnEgg(egg);
            }
        }
    }

    private void respawnEgg(Egg egg) {
        World world = Bukkit.getWorld(egg.getWorldId());
        Block block = world.getBlockAtKey(egg.getBlockKey());
        Location location = block.getLocation();
        var eggPicker = new WeightedRandomPicker<>(eggConfig.get().getEggs(), EggDefinition::getProbability);
        EggDefinition newDefinition = eggPicker.pick();

        egg.setDefinition(newDefinition);
        egg.setArmorStand(placeEgg(location, newDefinition));
        egg.setNextRespawn(0);
    }

    private void initEggInputZones() {
        for (Zone zone : Wada.get().getZoneManager().getZonesById().values()) {
            if (!zone.getMetadata(EGG_INPUT_METADATA, false)) continue;

            eggInputZones.add(zone);
            zone.setOnPlayerCollision((player, state, _) -> {
                if (state != CollisionState.JOIN) return;
                EggRescuePlayer eventPlayer = player.getBungeePlayer();
                if (!eventPlayer.hasEgg()) return;
                eventPlayer.setPoints(eventPlayer.getPoints() + eventPlayer.getCurrentEgg().getDefinition().getPoints());
                eventPlayer.setCurrentEgg(null);

                Wada wada = Wada.get();
                wada.getPathArrowManager().removeAll(player);
                wada.getWorldMarkerManager().getMarkers(player).stream()
                        .filter(m -> EGG_INPUT_METADATA.equals(m.getKey()))
                        .forEach(m -> wada.getWorldMarkerManager().remove(m, player));
            });
        }
    }

    public void indicateEggInputZone(Player player) {
        Wada wada = Wada.get();
        for (Zone zone : eggInputZones) {
            Location location = zone.getLocation();

            PathArrow arrow = PathArrow.builder()
                    .endLocation(location)
                    .build();
            wada.getPathArrowManager().show(arrow, player);

            WorldMarker marker = WorldMarker.builder()
                    .location(location)
                    .key(EGG_INPUT_METADATA)
                    .build();
            wada.getWorldMarkerManager().show(marker, player);
        }
    }

}
