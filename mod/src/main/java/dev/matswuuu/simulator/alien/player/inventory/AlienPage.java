package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.AlienTexture;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

public class AlienPage extends SelectablePage<Alien> {

    private static final String PAGE_ID = "alien";

    public AlienPage(InventoryMenu menu) {
        super(menu, PAGE_ID, "Пришельцы");
        iconElement.getDisplay()
                .setTexture(AlienTexture.INVENTORY_ALIEN)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("Здесь будут Ваши пришельцы");

        setSelectionEnabled(false);
        setDeletionEnabled(true);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<Alien> createElement(Alien alien) {
        return new SelectableItemElement<>(this, alien);
    }

}
