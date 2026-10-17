package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SettingsPage;
import gg.cristalix.enginex.element.AbstractElement;

import java.util.List;

public class AlienSettingsPage extends SettingsPage<AlienPlayerSettings> {

    public AlienSettingsPage(InventoryMenu menu) {
        super(menu);
    }

    @Override
    protected Class<AlienPlayerSettings> getSettingsClass() {
        return AlienPlayerSettings.class;
    }

    @Override
    protected List<AbstractElement<?>> build(AlienPlayerSettings settings) {
        List<AbstractElement<?>> rows = super.build(settings);
        rows.add(group("пришельцы",
                row("Авто-продажа ресурсов", toggle(settings.isEnableAutoSell(), this.settings::setEnableAutoSell))
                        .setTooltip("Работает только если куплено в Донат-магазине"),
                row("Авто-скрещивание пришельцев", toggle(settings.isEnableAutoMerge(), this.settings::setEnableAutoMerge))
                        .setTooltip("Работает только если куплено в Донат-магазине")
        ));
        return rows;
    }

}
