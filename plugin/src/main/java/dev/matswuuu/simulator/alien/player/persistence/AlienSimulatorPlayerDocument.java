package dev.matswuuu.simulator.alien.player.persistence;

import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.persistent.OreDocument;
import dev.matswuuu.simulator.alien.mine.persistent.OrePickaxeDocument;
import dev.matswuuu.simulator.alien.mine.persistent.OreRecyclerDocument;
import dev.matswuuu.simulator.alien.mine.persistent.UfoDocument;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.autogrower.persistent.AutoGrowerDocument;
import dev.matswuuu.simulator.alien.incubator.AutoIncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.persistent.AutoIncubatorSlotDocument;
import dev.matswuuu.simulator.alien.incubator.persistent.FactorySlotDocument;
import dev.matswuuu.simulator.alien.incubator.persistent.IncubatorSlotDocument;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class AlienSimulatorPlayerDocument extends SimulatorPlayerDocument<AlienSimulatorPlayer> {

    private List<IncubatorSlotDocument> incubatorSlots = new ArrayList<>();
    private List<FactorySlotDocument> factorySlots = new ArrayList<>();
    private List<AutoIncubatorSlotDocument> autoIncubatorSlots = new ArrayList<>();
    private List<AutoGrowerDocument> autoGrowers = new ArrayList<>();
    private List<OreDocument> ores = new ArrayList<>();
    private OreRecyclerDocument oreRecycler;
    private OrePickaxeDocument pickaxe;
    private UfoDocument ufo;

    @Override
    protected AlienSimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

    @Override
    protected PlayerSettingsDocument<?> createSettings() {
        return new AlienPlayerSettingsDocument();
    }

    @Override
    public void write(AlienSimulatorPlayer player) {
        super.write(player);
        setIncubatorSlots(player.getIncubatorSlots().values().stream()
                .map(IncubatorSlotDocument::from)
                .toList());
        setFactorySlots(player.getFactorySlots().values().stream()
                .map(FactorySlotDocument::from)
                .toList());
        setAutoIncubatorSlots(player.getAutoIncubatorSlots().values().stream()
                .map(AutoIncubatorSlotDocument::from)
                .toList());
        setAutoGrowers(player.getAutoGrowers().values().stream()
                .map(AutoGrowerDocument::from)
                .toList());
        // Only ores still waiting to respawn are saved; every other ore is rebuilt from the map's
        // preset on load (see Ore#isAwaitingRespawn). Saving the whole mine used to cost about
        // 1000 entries per player, around 80% of a player document.
        long now = System.currentTimeMillis();
        setOres(player.streamOres()
                .filter(ore -> ore.isAwaitingRespawn(now))
                .map(GameObjectDocument::<Ore, OreDocument>from)
                .toList());
        setOreRecycler(OreRecyclerDocument.from(player.getOreRecycler()));
        if (player.getPickaxe() != null) {
            setPickaxe(GameObjectDocument.from(player.getPickaxe()));
        }
        if (player.getUfo() != null) {
            setUfo(GameObjectDocument.from(player.getUfo()));
        }
    }

    @Override
    public AlienSimulatorPlayer read() {
        AlienSimulatorPlayer player = super.read();
        player.setIncubatorSlots(getIncubatorSlots().stream()
                .map(IncubatorSlotDocument::to)
                .collect(Collectors.toMap(IncubatorSlot::getSlotId, slot -> slot)));
        player.setFactorySlots(getFactorySlots().stream()
                .map(FactorySlotDocument::to)
                .collect(Collectors.toMap(FactorySlot::getSlotId, slot -> slot)));
        player.setAutoIncubatorSlots(getAutoIncubatorSlots().stream()
                .map(AutoIncubatorSlotDocument::to)
                .collect(Collectors.toMap(AutoIncubatorSlot::getSlotId, slot -> slot)));
        player.setAutoGrowers(getAutoGrowers().stream()
                .map(AutoGrowerDocument::to)
                .collect(Collectors.toMap(AutoGrower::getWorldId, autoGrower -> autoGrower)));

        Map<String, Map<Long, Ore>> oresMap = new Object2ObjectOpenHashMap<>();
        for (OreDocument doc : getOres()) {
            Ore ore = OreDocument.to(doc);
            oresMap.computeIfAbsent(ore.getWorldName(), _ -> new Long2ObjectOpenHashMap<>())
                    .put(doc.getBlockKey(), ore);
        }
        player.setOres(oresMap);

        player.setOreRecycler(OreRecyclerDocument.to(getOreRecycler()));

        if (getPickaxe() != null) {
            player.setPickaxe(OrePickaxeDocument.to(getPickaxe()));
        }
        if (getUfo() != null) {
            player.setUfo(GameObjectDocument.to(getUfo()));
        }

        return player;
    }

}
