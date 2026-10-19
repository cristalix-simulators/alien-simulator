package dev.matswuuu.simulator.alien.player;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;

public class AlienPlayerInventory extends SimulatorPlayerInventory {

    @Override
    public String getSection(String itemType) {
        return switch (itemType) {
            case Alien.TYPE -> Alien.TYPE;
            case AlienEgg.TYPE -> AlienEgg.TYPE;
            default -> super.getSection(itemType);
        };
    }

    /**
     * Re-sections loaded items so that items persisted under an outdated section
     * (e.g. eggs that used to live in {@link #OTHER}) end up where {@link #getSection(GameObject)}
     * expects them; otherwise they could not be found or removed by section.
     */
    @Override
    public void setItems(Multimap<String, GameObject> items) {
        Multimap<String, GameObject> sectioned = ArrayListMultimap.create();
        items.values().forEach(item -> sectioned.put(getSection(item), item));
        super.setItems(sectioned);
    }

}
