package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.incubator.IncubatorEggInfoMenu;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotPlaceMenu;
import dev.matswuuu.simulator.alien.player.inventory.AlienPage;
import dev.matswuuu.simulator.alien.player.inventory.OtherItemsPage;
import dev.matswuuu.simulator.alien.shop.*;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.alien.visual.incubator.IncubatorSlotManager;
import dev.matswuuu.simulator.alien.visual.text.WorldTextManager;
import dev.matswuuu.simulator.alien.world.DonateButtonData;
import dev.matswuuu.simulator.alien.world.IncubatorSlotData;
import dev.matswuuu.simulator.alien.world.TutorialButtonData;
import dev.matswuuu.simulator.alien.world.WorldTextData;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.xdark.clientapi.event.chat.ChatSend;
import gg.cristalix.enginex.Enginex;

public class AlienSimulatorMod extends SimulatorMod {

    @Override
    public String getBindCategory() {
        return "AlienSimulator";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new ShopMenuManager());
        registerBean(new DonateButtonManager());
        registerBean(new WorldTextManager());
        registerBean(new TutorialButtonManager());
        registerBean(new IncubatorSlotManager());
    }

    @Override
    protected void registerBinds() {
        super.registerBinds();
    }

    @Override
    public void onLoad() {
        super.onLoad();

        Enginex.registerEvent(ChatSend.class, event -> {
            if (event.getMessage().equals("1")) {
            } else if (event.getMessage().equals("2")) {
                new AutoGrowerMenu().open();
            }
        });
    }

    @Override
    public void asyncOnLoad() {
        super.asyncOnLoad();

        GameObject.REGISTRY.registerSubtype(GameResource.TYPE, GameResource.class);
        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
        GameObject.REGISTRY.registerSubtype(GameEgg.TYPE, GameEgg.class);
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, GameEgg.class);

        VisualObjectService visualObjectService = getBean(VisualObjectService.class);
        visualObjectService.registerVisualType(DonateButtonData.TYPE, DonateButtonData.class);
        visualObjectService.registerVisualType(WorldTextData.TYPE, WorldTextData.class);
        visualObjectService.registerVisualType(TutorialButtonData.TYPE, TutorialButtonData.class);
        visualObjectService.registerVisualType(IncubatorSlotData.TYPE, IncubatorSlotData.class);
        visualObjectService.registerManager(getBean(DonateButtonManager.class));
        visualObjectService.registerManager(getBean(WorldTextManager.class));
        visualObjectService.registerManager(getBean(TutorialButtonManager.class));
        visualObjectService.registerManager(getBean(IncubatorSlotManager.class));

        InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();
        inventoryMenu.addPage(new AlienPage(inventoryMenu));
        inventoryMenu.addPage(new PetPage(inventoryMenu));
        inventoryMenu.addPage(new AuraPage(inventoryMenu));
        inventoryMenu.addPage(new OtherItemsPage(inventoryMenu));
        inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));

        HudService hudService = getBean(HudService.class);
        hudService.getMainHud()
                .addBindElement(OPEN_REBIRTH_MENU, "1")
                .addBindElement(OPEN_INVENTORY, "2")
                .addValueElement(0, new ValueElement("ethereum", "\uE1CF", "Эфириум"))
                .addValueElement(0, new ValueElement("rebirth", "\uE0CE", "Перерождения"))
                .addValueElement(1, new ValueElement("money", "\uE108", "Деньги"));
        hudService.getTopHud()
                .addValueElements(
                        new ValueElement("played_time", "\uE0C3", "Время, проведенное в игре", true),
                        new ValueElement("top", "\uE120", "Ваше место в топе", true)
                );
    }

}
