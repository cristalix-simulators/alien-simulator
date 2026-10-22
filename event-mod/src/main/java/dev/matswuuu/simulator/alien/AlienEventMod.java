package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.alien.gun.GunService;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.Enginex;

public class AlienEventMod extends Mod {

    @Override
    public String getBindCategory() {
        return Enginex.getClientApi().languageManager().getCurrentLocale()
                .formatMessage(SimulatorI18n.of(AlienI18n.BIND_CATEGORY));
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new GunService());
    }

}
