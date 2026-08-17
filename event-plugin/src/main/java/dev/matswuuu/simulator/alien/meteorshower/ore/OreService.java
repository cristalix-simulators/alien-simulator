package dev.matswuuu.simulator.alien.meteorshower.ore;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.meteorshower.ore.config.OreConfig;
import dev.matswuuu.simulator.alien.meteorshower.ore.config.OreDefinition;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.util.RandomUtils;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.*;

public class OreService {

    private final Map<Long, Ore> ores = new Long2ObjectOpenHashMap<>();
    private final EventWorldService worldService;

    public OreService(EventWorldService worldService,
                      ConfigSupplier<OreConfig> oreConfig) {
        this.worldService = worldService;
        init(oreConfig.get());
    }

    private void init(OreConfig oreConfig) {
        Multimap<String, WorldPoint> allPoints = HashMultimap.create();

        for (EventWorld eventWorld : worldService.getWorlds()) {
            BaseWorld map = eventWorld.getMap();
            for (WorldPoint point : map.getPoints(oreConfig.getOrePoint())) {
                String[] tag = point.getTag().split(" ");
                String group = tag[0];
                allPoints.put(group, point);
            }
        }

        for (Collection<WorldPoint> points : allPoints.asMap().values()) {
            OreDefinition oreDefinition = RandomUtils.choice(oreConfig.getOres());
            initOres(points, oreDefinition);
        }
    }

    private void initOres(Collection<WorldPoint> points, OreDefinition oreDefinition) {
        for (WorldPoint point : points) {
            Material material = RandomUtils.choice(oreDefinition.getMaterials());
            Block block = point.getBlock();
            block.setType(material);

            long blockKey = block.getBlockKey();
            UUID worldId = block.getWorld().getUID();
            long respawnInterval = oreDefinition.getRespawnInterval().toMillis();
            Ore ore = new Ore(blockKey, worldId, oreDefinition.getPoints(), material, respawnInterval);
            ores.put(blockKey, ore);
        }
    }

    public Optional<Ore> getOre(Block block) {
        return Optional.ofNullable(ores.get(block.getBlockKey()));
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();
        for (Ore ore : ores.values()) {
            if (ore.getNextRespawn() > 0 && now >= ore.getNextRespawn()) {
                respawnOre(ore);
            }
        }
    }

    public void respawnOre(Ore ore) {
        World world = Bukkit.getWorld(ore.getWorldId());
        if (world == null) return;

        Block block = world.getBlockAtKey(ore.getBlockKey());
        block.setType(ore.getMaterial());
        ore.setNextRespawn(0);
    }

}
