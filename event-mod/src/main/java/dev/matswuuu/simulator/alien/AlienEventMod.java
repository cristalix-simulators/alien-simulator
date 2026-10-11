package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.alien.gun.GunService;

public class AlienEventMod extends Mod {

    @Override
    public String getBindCategory() {
        return "Симулятор пришельцев";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new GunService());
    }

}
