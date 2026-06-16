package dev.matswuuu.simulator.alien.incubator.persistent;

import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.egg.persistent.GameEggDocument;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import lombok.Data;

@Data
public class IncubatorSlotDocument {

    private String id;
    private String worldId;
    private int index;

    private long startTime;
    private GameEggDocument egg;

    private AlienDocument alien;

    public static IncubatorSlotDocument from(IncubatorSlot slot) {
        IncubatorSlotDocument document = new IncubatorSlotDocument();
        document.setId(slot.getId());
        document.setWorldId(slot.getWorldId());
        document.setIndex(slot.getIndex());
        document.setStartTime(slot.getStartTime());
        if (slot.getEgg() != null) {
            document.setEgg(GameEggDocument.from(slot.getEgg()));
            document.setStartTime(slot.getStartTime());
        }
        if (slot.getAlien() != null) {
            document.setAlien(AlienDocument.from(slot.getAlien()));
        }
        return document;
    }

    public static IncubatorSlot to(IncubatorSlotDocument document) {
        IncubatorSlot slot = new IncubatorSlot(
                document.getId(),
                document.getWorldId(),
                document.getIndex()
        );
        if (document.getEgg() != null) {
            slot.setEgg(GameEggDocument.to(document.getEgg()));
            slot.setStartTime(document.getStartTime());
        }
        if (document.getAlien() != null) {
            slot.setAlien(AlienDocument.to(document.getAlien()));
        }
        return slot;
    }

}
