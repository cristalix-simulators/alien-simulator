package dev.matswuuu.simulator.alien.incubator.persistent;

import dev.matswuuu.simulator.alien.alien.persistent.AlienDocument;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class FactorySlotDocument extends SlotDocument {

    private AlienDocument alien;

    public static FactorySlotDocument from(FactorySlot slot) {
        FactorySlotDocument document = new FactorySlotDocument();
        document.writeBase(slot);
        if (slot.getAlien() != null) {
            document.setAlien(AlienDocument.from(slot.getAlien()));
        }
        return document;
    }

    public static FactorySlot to(FactorySlotDocument document) {
        FactorySlot slot = new FactorySlot(
                document.getId(),
                document.getWorldId(),
                document.getIndex()
        );
        if (document.getAlien() != null) {
            slot.setAlien(AlienDocument.to(document.getAlien()));
        }
        return slot;
    }

}
