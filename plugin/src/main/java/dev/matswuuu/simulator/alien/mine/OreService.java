package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.requirement.config.MineOreRequirement;
import dev.matswuuu.simulator.alien.mine.config.OreConfig;
import dev.matswuuu.simulator.alien.mine.config.OreDefinition;
import dev.matswuuu.simulator.alien.mine.donate.MineralDoublerDonateProcessor;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.SoundUtils;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
public class OreService {

    public static final String ORE_POINT = "ore";
    private static final String MINING_ZONE = "mining-zone";
    public static final String INPUT_ZONE = "ore-input-zone";
    public static final String AFK_ZONE = "ore-recycler-afk-zone";

    private final Set<WorldOreDefinition> presetOres = new HashSet<>();
    private final Set<UUID> miningZonePlayers = new HashSet<>();
    private final SimulatorWorldService worldService;
    private final AlienSimulatorPlayerService playerService;
    private final GameObjectService gameObjectService;
    private final ConfigSupplier<OreConfig> oreConfig;
    private final RequirementService requirementService;

    public OreService(SimulatorWorldService worldService,
                      AlienSimulatorPlayerService playerService,
                      GameObjectService gameObjectService,
                      ConfigSupplier<OreConfig> oreConfig,
                      RequirementService requirementService) {
        this.worldService = worldService;
        this.playerService = playerService;
        this.gameObjectService = gameObjectService;
        this.oreConfig = oreConfig;
        this.requirementService = requirementService;
        cacheOres();
    }

    public void updateOres() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            updateOres(simulatorPlayer);
            updatePlayerState(simulatorPlayer);
        }
    }

    private void updateOres(AlienSimulatorPlayer simulatorPlayer) {
        double oreRespawnSpeed = simulatorPlayer
                .getStatValue(AlienStat.ORE_RESPAWN_SPEED).add(1).toDouble();
        long current = System.currentTimeMillis();

        Set<Ore> toUpdate = new HashSet<>();
        for (Ore ore : simulatorPlayer.getOres()) {
            long nextRespawn = (long) (ore.getLastBreakTime()
                    + ore.getRespawnInterval().toMillis() / oreRespawnSpeed);

            if (nextRespawn > current) continue;
            if (!ore.isMined()) continue;

            randomizeOre(ore);
            ore.setLastBreakTime(current);
            toUpdate.add(ore);
        }
        updateOreBlocks(simulatorPlayer, toUpdate);
    }

    private void updateOreBlocks(AlienSimulatorPlayer simulatorPlayer, Collection<Ore> ores) {
        Player player = simulatorPlayer.getPlayer();
        if (player == null) return;

        World world = player.getWorld();
        Set<CustomBlockData> blocks = ores.stream()
                .filter(ore -> ore.getWorldId().equals(world.getUID()))
                .map(Ore::getCurrentBlockData)
                .collect(Collectors.toSet());
        PlayerUtils.sendBlockChanges(player, world, blocks);
    }

    public boolean isInMiningZone(AlienSimulatorPlayer simulatorPlayer) {
        SimulatorWorld world = simulatorPlayer.getCurrentWorld();
        BaseWorld map = world.getMap();
        Optional<WorldZone> zone = map.getZone(MINING_ZONE);
        return zone.isPresent() && zone.get().contains(simulatorPlayer.getPlayer());
    }

    private void updatePlayerState(AlienSimulatorPlayer simulatorPlayer) {
        UUID playerId = simulatorPlayer.getId();
        boolean wasInZone = miningZonePlayers.contains(playerId);
        boolean isInZone = isInMiningZone(simulatorPlayer);

        if (!wasInZone && isInZone) {
            givePickaxe(simulatorPlayer);
            miningZonePlayers.add(playerId);
        } else if (wasInZone && !isInZone) {
            removePickaxe(simulatorPlayer);
            miningZonePlayers.remove(playerId);
        }
    }

    public void givePickaxe(AlienSimulatorPlayer simulatorPlayer) {
        OrePickaxe pickaxe = simulatorPlayer.getPickaxe();
        if (pickaxe == null) return;

        ItemStack itemStack = ((ItemDisplay) pickaxe.getDisplay()).getItem();
        Player player = simulatorPlayer.getPlayer();
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, itemStack);
        }
    }

    private void removePickaxe(AlienSimulatorPlayer simulatorPlayer) {
        if (simulatorPlayer.getPickaxe() == null) return;

        Player player = simulatorPlayer.getPlayer();
        for (int i = 0; i < 9; i++) {
            player.getInventory().clear(i);
        }
    }

    private void cacheOres() {
        for (SimulatorWorld world : worldService.getWorlds()) {
            BaseWorld map = world.getMap();

            int count = 0;
            for (WorldPoint point : map.getPoints(ORE_POINT)) {
                OreDefinition oreDefinition = randomOreDefinition();
                Material material = randomMaterial(oreDefinition);

                String worldName = world.getId();
                Block block = point.getBlock();
                UUID worldId = block.getWorld().getUID();

                CustomBlockData blockData = CustomBlockData.builder()
                        .x(block.getX())
                        .y(block.getY())
                        .z(block.getZ())
                        .typeId(material.getId())
                        .hardness(oreDefinition.getHardness())
                        .build();
                presetOres.add(new WorldOreDefinition(worldName, worldId, blockData, oreDefinition));
                count++;
            }

            log.info("Cached ores. worldId={}, count={}", world.getId(), count);
        }
    }

    private OreDefinition randomOreDefinition() {
        List<OreDefinition> ores = new ArrayList<>(oreConfig.get().getOres());
        return ores.get(ThreadLocalRandom.current().nextInt(ores.size()));
    }

    private Material randomMaterial(OreDefinition oreDefinition) {
        List<Material> materials = new ArrayList<>(oreDefinition.getMaterials());
        return materials.get(ThreadLocalRandom.current().nextInt(materials.size()));
    }

    private void randomizeOre(Ore ore) {
        OreDefinition oreDefinition = randomOreDefinition();
        gameObjectService.normalize(oreDefinition, ore);

        Material material = randomMaterial(oreDefinition);
        CustomBlockData originalBlock = ore.getOriginalBlockData();
        CustomBlockData currentBlock = ore.getCurrentBlockData();
        applyBlockData(originalBlock, material, oreDefinition.getHardness());
        applyBlockData(currentBlock, material, oreDefinition.getHardness());
    }

    private void applyBlockData(CustomBlockData blockData, Material material, float hardness) {
        if (blockData == null) return;
        blockData.setTypeId(material.getId());
        blockData.setData((byte) 0);
        blockData.setHardness(hardness);
    }

    public void initializeOres(AlienSimulatorPlayer simulatorPlayer) {
        for (Ore ore : simulatorPlayer.getOres()) {
            String worldName = ore.getWorldName();
            CustomBlockData blockData = ore.getCurrentBlockData();
            boolean exists = blockData != null && presetOres.stream()
                    .anyMatch(v -> v.worldName().equals(worldName) && v.blockData().getKey() == blockData.getKey());
            if (!exists) {
                simulatorPlayer.removeOre(ore);
            }
        }

        for (WorldOreDefinition presetOre : presetOres) {
            String worldName = presetOre.worldName();
            UUID worldId = presetOre.worldId();
            CustomBlockData blockData = presetOre.blockData();
            OreDefinition oreDefinition = presetOre.oreDefinition();

            Ore ore = simulatorPlayer.getOre(worldName, blockData.getKey())
                    .orElseGet(() -> gameObjectService.create(oreDefinition));
            ore.setWorldName(worldName);
            ore.setWorldId(worldId);
            ore.setOriginalBlockData(blockData);

            if (ore.getCurrentBlockData() == null) {
                ore.setCurrentBlockData(new CustomBlockData(blockData));
            } else {
                CustomBlockData currentBlockData = ore.getCurrentBlockData();
                currentBlockData.setHardness(blockData.getHardness());
            }

            // The point's preset type is rolled again at every server start, so a loaded ore can carry
            // a different type than its point now has. normalize only applies a definition whose name
            // matches, which left such an ore without a respawn interval and broke updateOres for the
            // player. A loaded ore is always mined, and randomizeOre picks a new type when it
            // respawns, so adopting the point's current type loses nothing.
            if (!oreDefinition.supports(ore)) {
                ore.setName(oreDefinition.getName());
            }
            gameObjectService.normalize(oreDefinition, ore);
            simulatorPlayer.addOre(ore);

            CustomWorldData worldData = simulatorPlayer.getOrAddWorldData(worldId);
            worldData.addBlock(ore.getCurrentBlockData());
        }

        updateOreBlocks(simulatorPlayer, simulatorPlayer.getOres());
    }

    public void refreshMine(AlienSimulatorPlayer simulatorPlayer) {
        long current = System.currentTimeMillis();
        Set<Ore> toUpdate = new HashSet<>();
        for (Ore ore : simulatorPlayer.getOres()) {
            if (!ore.isMined()) continue;

            randomizeOre(ore);
            ore.setLastBreakTime(current - ore.getRespawnInterval().toMillis());
            toUpdate.add(ore);
        }
        updateOreBlocks(simulatorPlayer, toUpdate);
    }

    private static Set<Ore> filterMined(Collection<Ore> ores) {
        return ores.stream()
                .filter(ore -> !ore.isMined())
                .collect(Collectors.toSet());
    }

    /**
     * Breaks the ores of {@code ores} that are still standing and returns exactly those.
     *
     * <p>Returning the set rather than void is what lets {@code UfoService} credit the same count the
     * player would have earned by hand: it loots into the UFO's bag rather than the player's
     * inventory, so it cannot go through {@link #mineOre}, and it has to read back what was really
     * broken to keep its own progress in step with the blocks that disappeared.
     */
    public Set<Ore> breakOres(AlienSimulatorPlayer simulatorPlayer, Set<Ore> ores) {
        Set<Ore> standing = filterMined(ores);
        if (standing.isEmpty()) {
            return Collections.emptySet();
        }

        long now = System.currentTimeMillis();
        for (Ore ore : standing) {
            ore.setLastBreakTime(now);

            CustomBlockData playerBlock = ore.getCurrentBlockData();
            playerBlock.setTypeId(Material.AIR.getId());
            playerBlock.setData((byte) 0);
        }

        updateOreBlocks(simulatorPlayer, standing);
        return standing;
    }

    public void mineOre(AlienSimulatorPlayer simulatorPlayer, Set<Ore> ores) {
        Set<Ore> standing = filterMined(ores);
        if (standing.isEmpty()) {
            return;
        }

        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        for (Ore ore : standing) {
            ore.getLoot().forEach((name, amount) -> {
                RawOreItem rawOreItem = playerInventory.<RawOreItem>getItem(name).orElse(null);
                if (rawOreItem == null) {
                    rawOreItem = gameObjectService.create(name);
                    if (!playerService.addItem(simulatorPlayer, rawOreItem)) {
                        return;
                    }
                }

                rawOreItem.setQuantity(rawOreItem.getQuantity().add(calculateOreCount(simulatorPlayer, amount)));
            });
        }

        breakOres(simulatorPlayer, standing);
        creditMinedOres(simulatorPlayer, standing.size());
        SoundUtils.play(simulatorPlayer.getPlayer(), oreConfig.get().getOreMineSound());
    }

    /**
     * Credits {@code count} mined ore blocks to everything a mining hit feeds.
     *
     * <p>Separate from {@link #mineOre} because the UFO mines without looting into the player's
     * inventory - it fills its own bag, see {@code UfoService} - and used to break its ores outright,
     * skipping the requirement entirely. A player whose ores were being mined for them therefore
     * had a mine-ore quest, its guide stage and the battle pass dailies that could not advance at
     * all, while the block count they were being credited for went up on screen.
     */
    public void creditMinedOres(AlienSimulatorPlayer simulatorPlayer, int count) {
        if (count <= 0) {
            return;
        }

        requirementService.callListeners(
                simulatorPlayer,
                MineOreRequirement.class,
                new RequirementListener.Context(Map.of(
                        MineOreRequirement.QUANTITY, new BigNumber(count)
                ))
        );
    }

    public BigNumber calculateOreCount(AlienSimulatorPlayer simulatorPlayer,
                                       BigNumber baseQuantity) {
        return OreCalculator.oreCount(simulatorPlayer, baseQuantity, oreConfig);
    }

    private record WorldOreDefinition(String worldName,
                                      UUID worldId,
                                      CustomBlockData blockData,
                                      OreDefinition oreDefinition) {

    }

}
