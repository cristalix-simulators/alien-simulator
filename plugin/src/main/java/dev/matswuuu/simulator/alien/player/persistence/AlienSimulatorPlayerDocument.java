package dev.matswuuu.simulator.alien.player.persistence;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.mine.Ore;
import dev.matswuuu.simulator.alien.mine.persistent.OreDocument;
import dev.matswuuu.simulator.alien.mine.persistent.OrePickaxeDocument;
import dev.matswuuu.simulator.alien.mine.persistent.UfoDocument;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.autogrower.persistent.AutoGrowerDocument;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.persistent.IncubatorSlotDocument;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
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
    private List<AutoGrowerDocument> autoGrowers = new ArrayList<>();
    private List<AlienDocument> aliens = new ArrayList<>();
    private List<GameObjectDocument<GameObject>> items = new ArrayList<>();
    private List<OreDocument> ores = new ArrayList<>();
    private OrePickaxeDocument pickaxe;
    private UfoDocument ufo;

    @Override
    protected AlienSimulatorPlayer createPlayer(UUID playerId) {
        return new AlienSimulatorPlayer(playerId);
    }

    @Override
    public void write(AlienSimulatorPlayer player) {
        super.write(player);
        setIncubatorSlots(player.getIncubatorSlots().values().stream()
                .map(IncubatorSlotDocument::from)
                .toList());
        setAutoGrowers(player.getAutoGrowers().values().stream()
                .map(AutoGrowerDocument::from)
                .toList());

        AlienPlayerInventory playerInventory = player.getInventory();
        setAliens(playerInventory.getAliens().stream()
                .map(GameObjectDocument::<Alien, AlienDocument>from)
                .toList());
        setItems(playerInventory.getItems().stream()
                .map(GameObjectDocument::<GameObject, GameObjectDocument<GameObject>>from)
                .toList());
        setOres(player.getOres().stream()
                .map(GameObjectDocument::<Ore, OreDocument>from)
                .toList());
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
        player.setAutoGrowers(getAutoGrowers().stream()
                .map(AutoGrowerDocument::to)
                .collect(Collectors.toMap(AutoGrower::getWorldId, autoGrower -> autoGrower)));
        AlienPlayerInventory playerInventory = player.getInventory();
        playerInventory.setAliens(getAliens().stream()
                .map(AlienDocument::to)
                .collect(Collectors.toList()));
        playerInventory.setItems(getItems().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toList()));

        Map<String, Map<Long, Ore>> oresMap = new Object2ObjectOpenHashMap<>();
        for (OreDocument doc : getOres()) {
            Ore ore = OreDocument.to(doc);
            oresMap.computeIfAbsent(ore.getWorldName(), _ -> new Long2ObjectOpenHashMap<>())
                    .put(doc.getBlockKey(), ore);
        }
        player.setOres(oresMap);

        if (getPickaxe() != null) {
            player.setPickaxe(OrePickaxeDocument.to(getPickaxe()));
        }

        if (getUfo() != null) {
            player.setUfo(GameObjectDocument.to(getUfo()));
        }

        return player;
    }

}
