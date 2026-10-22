package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.incubator.AutoIncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.recycler.OreRecycler;
import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.persistence.AlienSimulatorPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Data
public class AlienSimulatorPlayer extends SimulatorPlayer {

    private Map<Integer, IncubatorSlot> incubatorSlots = new HashMap<>();
    private Map<Integer, FactorySlot> factorySlots = new HashMap<>();
    private Map<Integer, AutoIncubatorSlot> autoIncubatorSlots = new HashMap<>();
    private Map<String, AutoGrower> autoGrowers = new HashMap<>();
    private Map<String, Map<Long, Ore>> ores = new Object2ObjectOpenHashMap<>();
    private OreRecycler oreRecycler = new OreRecycler();
    private OrePickaxe pickaxe;
    private ServerUfo ufo;

    public AlienSimulatorPlayer(UUID id) {
        super(id);
        registerStatProvider(() ->
                factorySlots.values().stream()
                        .map(FactorySlot::getAlien)
                        .filter(Objects::nonNull)
                        .flatMap(alien -> alien.getStats().stream())
                        .toList()
        );
    }

    @Override
    public SimulatorPlayerInventory createInventory() {
        return new AlienPlayerInventory();
    }

    @Override
    public SimulatorPlayerSettings createSettings() {
        return new AlienPlayerSettings();
    }

    @Override
    public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
        AlienSimulatorPlayerDocument document = new AlienSimulatorPlayerDocument();
        document.write(this);
        return document;
    }

    public Optional<IncubatorSlot> getIncubatorSlot(int slotId) {
        return Optional.ofNullable(incubatorSlots.get(slotId));
    }

    public Optional<FactorySlot> getFactorySlot(int slotId) {
        return Optional.ofNullable(factorySlots.get(slotId));
    }

    public Optional<AutoIncubatorSlot> getAutoIncubatorSlot(int slotId) {
        return Optional.ofNullable(autoIncubatorSlots.get(slotId));
    }

    public Set<IncubatorSlot> getAvailableIncubatorSlots(String worldId) {
        return incubatorSlots.values().stream()
                .filter(Slot::isAvailable)
                .filter(incubatorSlot -> incubatorSlot.getWorldId().equals(worldId))
                .collect(Collectors.toSet());
    }

    public Set<FactorySlot> getFactorySlots(String worldId) {
        return factorySlots.values().stream()
                .filter(factorySlot -> factorySlot.getWorldId().equals(worldId))
                .collect(Collectors.toSet());
    }

    public Optional<AutoGrower> getAutoGrower(String worldId) {
        return Optional.ofNullable(autoGrowers.get(worldId));
    }

    public Optional<Ore> getOre(String worldName, long blockKey) {
        Map<Long, Ore> blockKey2Ore = ores.get(worldName);
        if (blockKey2Ore == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(blockKey2Ore.get(blockKey));
    }

    public void addOre(Ore ore) {
        String worldName = ore.getWorldName();
        long blockKey = ore.getCurrentBlockData().getKey();
        ores.computeIfAbsent(worldName, _ -> new Long2ObjectOpenHashMap<>()).put(blockKey, ore);
    }

    public void removeOre(Ore ore) {
        ores.entrySet().removeIf(e -> {
            var entries = e.getValue().entrySet();
            entries.removeIf(e2 -> e2.getValue().equals(ore));
            return entries.isEmpty();
        });
    }

    /**
     * Streams the live ore collection without copying it into a new set, so hot paths
     * (for example the UFO scan) do not pay for hashing every {@link Ore} on each tick.
     */
    public Stream<Ore> streamOres() {
        return ores.values().stream()
                .flatMap(v -> v.values().stream());
    }

    public Set<Ore> getOres() {
        return streamOres().collect(Collectors.toSet());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof AlienSimulatorPlayer that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

}
