package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.V3;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public class GlossaryMenu extends AbstractMenu {

    private Switcher categorySwitcher;

    public GlossaryMenu() {
        categorySwitcher();

        setCategories(Arrays.asList("Питомцы", "Ауры", "Инопланетяне"));

        getRootElement()
                .addChild(categorySwitcher, new GlossaryPage("pet"));
        setHeader("Глоссарий");
    }

    public void categorySwitcher() {
        this.categorySwitcher = new Switcher();
        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {

        });
    }

    public void setCategories(List<String> categories) {
        categorySwitcher.setNames(categories);
        categorySwitcher.setSize(new V3(1244, 38));

        Enginex.sendChatMessage(categorySwitcher.getSizeX());
        double sizeX = categorySwitcher.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));
        categorySwitcher.setSelectedInstant(0, true);
    }

}
