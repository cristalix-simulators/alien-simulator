package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.AlienTexture;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.SelectablePage;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class OtherItemsPage extends SelectablePage<GameObject> {

    private static final String PAGE_ID = "other";

    public OtherItemsPage(InventoryMenu menu) {
        super(menu, PAGE_ID, "Прочее");
        iconElement.getDisplay()
                .setTexture(AlienTexture.INVENTORY_OTHER)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("Здесь будут остальные Ваши предметы");

        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<GameObject> createElement(GameObject gameObject) {
        return new SelectableItemElement<>(this, gameObject);
    }

    @Override
    protected List<GameObject> sort(Collection<GameObject> items) {
        return items.stream()
                .sorted(Comparator.comparing(o -> o.getClass().getName())
                        .thenComparing(o -> o instanceof HasRarity ? ((HasRarity) o).getRarity().ordinal() : 0))
                .collect(Collectors.toList());
    }

}
