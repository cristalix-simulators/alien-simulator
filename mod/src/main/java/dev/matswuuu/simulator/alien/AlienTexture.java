package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.xdark.clientapi.resource.ResourceLocation;
import lombok.experimental.UtilityClass;

import static dev.matswuuu.simulator.SimulatorTexture.BASE;
import static dev.matswuuu.simulator.SimulatorTexture.register;

@UtilityClass
public class AlienTexture {

    public final ResourceLocation WORLD_BIND = register(BASE + "hotbar/hotbar_swap.png");
    public final ResourceLocation INVENTORY_BIND = register(BASE + "hotbar/hotbar_bag.png");
    public final ResourceLocation INVENTORY_PROFILE = register(BASE + "menu/menu_profile.png");
    public final ResourceLocation INVENTORY_ALIEN = register(BASE + "menu/menu_alien.png");
    public final ResourceLocation INVENTORY_OTHER = register(BASE + "menu/menu_other.png");
    public final ResourceLocation DONATE_MENU_BACKGROUND = register(BASE + "donate/donate_theme.png");
    public final ResourceLocation EVOLITE = register(BASE + "menu/evolite.png");
    public final ResourceLocation CRYSTALS = register(BASE + "crystal/crystals.png");

}
