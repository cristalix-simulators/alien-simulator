package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.AlienTexture;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryPage;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AlienPage extends SelectablePage<Alien> {

    private static final String PAGE_ID = "alien";

    public AlienPage(InventoryMenu menu) {
        super(menu, PAGE_ID);
        iconElement.getDisplay()
                .setTexture(AlienTexture.INVENTORY_ALIEN)
                .setSize(new V3(48, 48));
        iconElement.setTooltip("Инопланетяне");
        emptyTextElement.setValue("Здесь будут Ваши инопланетяне");

        setSelectionEnabled(false);
        setDeletionEnabled(true);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<Alien> createElement(Alien alien) {
        return new SelectableItemElement<>(this, alien);
    }

    @Override
    protected List<Alien> sort(Collection<Alien> items) {
        return items.stream()
                .sorted(Comparator.comparing(Alien::getRarity).reversed())
                .collect(Collectors.toList());
    }

}
