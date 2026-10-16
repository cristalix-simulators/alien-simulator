package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.mine.recycler.OreRecycler;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Data
public class OreRecyclerDocument {

    private Set<RawOreItemDocument> inputItems = new HashSet<>();
    private long nextRecycleTime;
    private long recyclingStartTime;
    private long lastProcessTime;

    public static OreRecyclerDocument from(OreRecycler oreRecycler) {
        OreRecyclerDocument document = new OreRecyclerDocument();
        document.setInputItems(oreRecycler.getInputItems().values().stream()
                .map(GameObjectDocument::<RawOreItem, RawOreItemDocument>from)
                .collect(Collectors.toSet()));
        document.setNextRecycleTime(oreRecycler.getNextRecycleTime());
        document.setRecyclingStartTime(oreRecycler.getRecyclingStartTime());
        document.setLastProcessTime(oreRecycler.getLastProcessTime());
        return document;
    }

    public static OreRecycler to(OreRecyclerDocument document) {
        OreRecycler oreRecycler = new OreRecycler();
        oreRecycler.setInputItems(document.getInputItems().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toMap(GameObject::getName, Function.identity())));
        oreRecycler.setNextRecycleTime(document.getNextRecycleTime());
        oreRecycler.setRecyclingStartTime(document.getRecyclingStartTime());
        oreRecycler.setLastProcessTime(document.getLastProcessTime());
        return oreRecycler;
    }

}
