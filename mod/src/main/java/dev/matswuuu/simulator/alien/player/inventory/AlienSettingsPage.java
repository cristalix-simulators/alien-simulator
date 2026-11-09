package dev.matswuuu.simulator.alien.player.inventory;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.player.AlienPlayerSettings;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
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
        rows.add(group(SimulatorI18n.of(AlienI18n.SETTINGS_ALIENS_GROUP),
                row(SimulatorI18n.of(AlienI18n.SETTINGS_AUTO_SELL), toggle(settings.isEnableAutoSell(), this.settings::setEnableAutoSell))
                        .setTooltip(SimulatorI18n.of(AlienI18n.SETTINGS_AUTO_SELL_TOOLTIP)),
                row(SimulatorI18n.of(AlienI18n.SETTINGS_AUTO_MERGE), toggle(settings.isEnableAutoMerge(), this.settings::setEnableAutoMerge))
                        .setTooltip(SimulatorI18n.of(AlienI18n.SETTINGS_AUTO_SELL_TOOLTIP))
        ));
        return rows;
    }

}
