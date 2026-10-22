package dev.matswuuu.simulator.alien.incubator.persistent;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.incubator.AutoIncubatorSlot;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class AutoIncubatorSlotDocument extends SlotDocument {

    private List<GameEggDocument> inputEggs = new ArrayList<>();
    private GameEggDocument egg;
    private List<AlienDocument> outputAliens = new ArrayList<>();

    public static AutoIncubatorSlotDocument from(AutoIncubatorSlot slot) {
        AutoIncubatorSlotDocument document = new AutoIncubatorSlotDocument();
        document.writeBase(slot);
        document.setInputEggs(slot.getInputEggs().stream()
                .map(GameObjectDocument::<AlienEgg, GameEggDocument>from)
                .toList());
        if (slot.getEgg() != null) {
            document.setEgg(GameObjectDocument.from(slot.getEgg()));
        }
        document.setOutputAliens(slot.getOutputAliens().stream()
                .map(GameObjectDocument::<Alien, AlienDocument>from)
                .toList());
        return document;
    }

    public static AutoIncubatorSlot to(AutoIncubatorSlotDocument document) {
        AutoIncubatorSlot slot = new AutoIncubatorSlot(
                document.getId(),
                document.getWorldId(),
                document.getIndex()
        );
        slot.setInputEggs(document.getInputEggs().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toList()));
        if (document.getEgg() != null) {
            slot.setEgg(GameObjectDocument.to(document.getEgg()));
        }
        slot.setOutputAliens(document.getOutputAliens().stream()
                .map(GameObjectDocument::to)
                .collect(Collectors.toList()));
        return slot;
    }

}
