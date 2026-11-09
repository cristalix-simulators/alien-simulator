package dev.matswuuu.simulator.alien.eggrescue.egg;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.eggrescue.egg.config.EggConfig;
import dev.matswuuu.simulator.alien.eggrescue.egg.config.EggDefinition;
import dev.matswuuu.simulator.alien.eggrescue.player.EggRescuePlayer;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.player.AlienStatisticsKey;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.util.Humanizer;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.common.world.collision.data.CollisionState;
import gg.cristalix.wada.component.alert.data.ToastMessage;
import gg.cristalix.wada.component.patharrow.data.PathArrow;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import gg.cristalix.wada.component.zone.data.Zone;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;

import java.util.*;

public class EggService {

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
        EggConfig config = eggConfig.get();
        String eggPoint = config.getEggPoint();
        worldService.getWorlds().stream()
                .map(EventWorld::getMap)
                .flatMap(map -> map.getPoints(eggPoint).stream())
                .forEach(point -> spawnEgg(point.getAdjustedLocation()));
    }

    private void spawnEgg(Location location) {
        Block block = location.getBlock();
        long blockKey = block.getBlockKey();
        Egg egg = new Egg(location);
        eggs.put(blockKey, egg);
        respawnEgg(egg);
    }

    private ArmorStand placeEgg(Location location, EggDefinition definition) {
        location.getBlock().setType(Material.BARRIER);

        ArmorStand armorStand = location.getWorld().spawn(location, ArmorStand.class, stand -> {
            stand.setGravity(false);
            stand.setCanTick(false);
            stand.setCanMove(false);
            stand.setSmall(true);
            stand.setInvulnerable(true);
        });

        ModelDisplayUtils.applyModel(armorStand, definition.getModelDisplay());
        return armorStand;
    }

    private void removeEgg(Egg egg) {
        Block block = egg.getLocation().getBlock();
        block.setType(Material.AIR);

        ArmorStand armorStand = egg.getArmorStand();
        armorStand.remove();
    }

    public Optional<Egg> getEgg(Block block) {
        return Optional.ofNullable(eggs.get(block.getBlockKey()));
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();
        for (Egg egg : eggs.values()) {
            if (!egg.isPlaced() && now >= egg.getNextRespawn()) {
                respawnEgg(egg);
            }
        }
    }

    private void respawnEgg(Egg egg) {
        Location location = egg.getLocation();
        var eggPicker = new WeightedRandomPicker<>(eggConfig.get().getEggs(), EggDefinition::getProbability);
        EggDefinition newDefinition = eggPicker.pick();

        egg.setDefinition(newDefinition);
        egg.setArmorStand(placeEgg(location, newDefinition));
        egg.setPlaced(true);
        egg.setNextRespawn(0);
    }

    private void initEggInputZones() {
        Wada wada = Wada.get();
        for (Zone zone : wada.getZoneManager().getZonesById().values()) {
            if (!zone.getMetadata(EGG_INPUT_METADATA, false)) continue;

            eggInputZones.add(zone);
            zone.setOnPlayerCollision((player, state, _) -> {
                if (state != CollisionState.JOIN) return;
                EggRescuePlayer eventPlayer = player.getBungeePlayer();
                if (!eventPlayer.hasEgg()) return;

                Egg currentEgg = eventPlayer.getCurrentEgg();
                EggDefinition eggDefinition = currentEgg.getDefinition();
                eventPlayer.setGamePoints(eventPlayer.getGamePoints() + eggDefinition.getPoints());
                eventPlayer.setCurrentEgg(null);

                for (int i = 0; i < 9; i++) {
                    player.getInventory().setItem(i, null);
                }

                wada.getPathArrowManager().removeAll(player);
                wada.getWorldMarkerManager().getMarkers(player).stream()
                        .filter(m -> EGG_INPUT_METADATA.equals(m.getKey()))
                        .forEach(m -> wada.getWorldMarkerManager().remove(m, player));

                eventPlayer.addStatistic(AlienStatisticsKey.EGG_RESCUED, 1);

                NotificationService.send(eventPlayer,
                        AlienI18n.EGG_RESCUED,
                        eggDefinition.getPoints(),
                        SimulatorI18n.of(Humanizer.plural(eggDefinition.getPoints(),
                                AlienI18n.EGG_POINT_ONE,
                                AlienI18n.EGG_POINT_FEW,
                                AlienI18n.EGG_POINT_MANY))
                );
            });
        }
    }

    private void indicateEggInputZone(Player player) {
        for (Zone zone : eggInputZones) {
            Location location = zone.getLocation();

            PathArrow arrow = PathArrow.builder()
                    .endLocation(location)
                        .color(Palette.GREEN)
                    .build();
            Wada.get().getPathArrowManager().show(arrow, player);

            WorldMarker marker = WorldMarker.builder()
                    .key(EGG_INPUT_METADATA)
                    .location(location)
                    .emoji("\uE33E")
                    .ownerName(SimulatorI18n.of(AlienI18n.EGG_DELIVERY_ZONE))
                    .color(Palette.GREEN)
                    .build();
            Wada.get().getWorldMarkerManager().show(marker, player);
        }
    }

    public void removeEgg(EggRescuePlayer eventPlayer) {
        if (!eventPlayer.hasEgg()) return;

        Player player = eventPlayer.getPlayer();
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, null);
        }

        Wada.get().getPathArrowManager().removeAll(player);
        Wada.get().getWorldMarkerManager().getMarkers(player).stream()
                .filter(m -> EGG_INPUT_METADATA.equals(m.getKey()))
                .forEach(m -> Wada.get().getWorldMarkerManager().remove(m, player));

        eventPlayer.setCurrentEgg(null);
    }

    public void giveEgg(EggRescuePlayer eventPlayer, Egg egg) {
        if (eventPlayer.hasEgg()) {
            NotificationService.send(eventPlayer, SimulatorI18n.of(AlienI18n.EGG_LIMIT));
            return;
        }
        if (egg.getNextRespawn() > 0) {
            return;
        }

        eventPlayer.setCurrentEgg(egg);

        Player player = eventPlayer.getPlayer();
        EggDefinition eggDefinition = egg.getDefinition();
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, eggDefinition.getItemStack().getItemStack());
        }

        egg.setNextRespawn(System.currentTimeMillis() + eggDefinition.getRespawnInterval().toMillis());
        egg.setPlaced(false);
        removeEgg(egg);
        indicateEggInputZone(player);
    }

}
