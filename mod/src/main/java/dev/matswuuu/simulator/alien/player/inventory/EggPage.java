package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.AlienTexture;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.Collections;
import java.util.List;

public class EggPage extends SelectablePage<AlienEgg> {

    private static final String PAGE_ID = AlienEgg.TYPE;

    public EggPage(InventoryMenu menu) {
        super(menu, PAGE_ID, SimulatorI18n.of(AlienI18n.INVENTORY_EGGS_PAGE));
        iconElement.getDisplay()
                .setTexture(AlienTexture.INVENTORY_EGG)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue(SimulatorI18n.of(AlienI18n.INVENTORY_EGGS_EMPTY));

        setSelectionEnabled(false);
        setDeletionEnabled(true);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<AlienEgg> createElement(AlienEgg egg) {
        return new SelectableItemElement<>(this, egg);
    }

    @Override
    protected List<String> getFooterText() {
        return Collections.singletonList(SimulatorI18n.of(AlienI18n.INVENTORY_DELETE));
    }

}
