package dev.matswuuu.simulator.alien.incubator.autogrower.persistent;

import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class AutoGrowerDocument {

    private String worldId;
    private List<GameEggDocument> inputEggs = new ArrayList<>();
    private List<AlienDocument> outputAliens = new ArrayList<>();
    private Map<Integer, UUID> usedSlots = new HashMap<>();
    private boolean enabled = true;
    private boolean autoMerge = false;

    public static AutoGrowerDocument from(AutoGrower autoGrower) {
        AutoGrowerDocument document = new AutoGrowerDocument();
        document.setWorldId(autoGrower.getWorldId());
        document.setInputEggs(autoGrower.getInputEggs().stream()
                .map(GameObjectDocument::<AlienEgg, GameEggDocument>from)
                .toList());
        document.setOutputAliens(autoGrower.getOutputAliens().stream()
                .map(GameObjectDocument::<Alien, AlienDocument>from)
                .toList());
        document.setUsedSlots(new HashMap<>(autoGrower.getUsedSlots()));
        document.setEnabled(autoGrower.isEnabled());
        document.setAutoMerge(autoGrower.isAutoMerge());
        return document;
    }

    public static AutoGrower to(AutoGrowerDocument document) {
        AutoGrower autoGrower = new AutoGrower(document.getWorldId());
        autoGrower.setInputEggs(document.getInputEggs().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toList()));
        autoGrower.setOutputAliens(document.getOutputAliens().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toList()));
        autoGrower.setUsedSlots(new HashMap<>(document.getUsedSlots()));
        autoGrower.setEnabled(document.isEnabled());
        autoGrower.setAutoMerge(document.isAutoMerge());
        return autoGrower;
    }

}
