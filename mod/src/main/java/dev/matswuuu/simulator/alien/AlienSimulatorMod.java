package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.alien.admin.ModelPreviewer;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.inventory.AlienPage;
import dev.matswuuu.simulator.alien.player.inventory.OtherItemsPage;
import dev.matswuuu.simulator.alien.shop.ShopMenuManager;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.alien.visual.incubator.IncubatorSlotManager;
import dev.matswuuu.simulator.alien.visual.recycler.OreRecyclerBarManager;
import dev.matswuuu.simulator.alien.visual.text.WorldTextManager;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.alien.world.*;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.glossary.GlossaryMenuManager;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.pet.PetService;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.SettingsPage;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.matswuuu.simulator.quest.DraggableContainer;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.xdark.clientapi.event.chat.ChatSend;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.concurrent.ThreadLocalRandom;

public class AlienSimulatorMod extends SimulatorMod {

    @Override
    public String getBindCategory() {
        return "Alien Simulator";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new PetService());
        registerBean(new ModelPreviewer());
        registerBean(new ShopMenuManager());
        registerBean(new GlossaryMenuManager());
        DonateButtonManager donateButtonManager = registerBean(new DonateButtonManager());
        WorldTextManager worldTextManager = registerBean(new WorldTextManager());
        TutorialButtonManager tutorialButtonManager = registerBean(new TutorialButtonManager());
        IncubatorSlotManager incubatorSlotManager = registerBean(new IncubatorSlotManager());
        OreRecyclerBarManager oreRecyclerBarManager = registerBean(new OreRecyclerBarManager());

        GameObject.REGISTRY.registerSubtype(GameResource.TYPE, GameResource.class);
        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
        GameObject.REGISTRY.registerSubtype(GameEgg.TYPE, GameEgg.class);
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
        GameObject.REGISTRY.registerSubtype(OrePickaxe.TYPE, OrePickaxe.class);
        GameObject.REGISTRY.registerSubtype(Ufo.TYPE, Ufo.class);
        GameObject.REGISTRY.registerSubtype(RawOreItem.TYPE, RawOreItem.class);
        GameObject.REGISTRY.registerSubtype(Evolite.TYPE, Evolite.class);

        VisualObjectService visualObjectService = getBean(VisualObjectService.class);
        visualObjectService.registerVisualType(DonateButtonData.TYPE, DonateButtonData.class);
        visualObjectService.registerVisualType(WorldTextData.TYPE, WorldTextData.class);
        visualObjectService.registerVisualType(TutorialButtonData.TYPE, TutorialButtonData.class);
        visualObjectService.registerVisualType(IncubatorSlotData.TYPE, IncubatorSlotData.class);
        visualObjectService.registerVisualType(OreRecyclerBarData.TYPE, OreRecyclerBarData.class);
        visualObjectService.registerManager(donateButtonManager);
        visualObjectService.registerManager(worldTextManager);
        visualObjectService.registerManager(tutorialButtonManager);
        visualObjectService.registerManager(incubatorSlotManager);
        visualObjectService.registerManager(oreRecyclerBarManager);
    }

    @Override
    protected void registerBinds() {
        super.registerBinds();
    }

    @Override
    public void init() {
        super.init();

        InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();
        inventoryMenu.addPage(new AlienPage(inventoryMenu));
        inventoryMenu.addPage(new PetPage(inventoryMenu));
        inventoryMenu.addPage(new AuraPage(inventoryMenu));
        inventoryMenu.addPage(new OtherItemsPage(inventoryMenu));
        inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));
        inventoryMenu.addPage(new SettingsPage(inventoryMenu));

        HudService hudService = getBean(HudService.class);
        MainHud mainHud = hudService.getMainHud()
                .addBindElement(OPEN_WORLD_TELEPORT, AlienTexture.WORLD_BIND)
                .addBindElement(OPEN_INVENTORY, AlienTexture.INVENTORY_BIND)
                .addValueElement(0, new ValueElement("ethereum", "\uE1CF", "Эфириум"))
                .addValueElement(0, new ValueElement("rebirth", "\uE0CE", "Перерождения"))
                .addValueElement(1, new ValueElement("money", "\uE108", "Деньги"));
        TopHud topHud = hudService.getTopHud()
                .addValueElements(
                        new ValueElement("playtime", "\uE0C3", "Время, проведенное в игре", true),
                        new ValueElement("top", "\uE120", "Ваше место в топе", true)
                );

        hudService.registerHudUpdater("ethereum", String.class, data -> mainHud.updateText("ethereum", data));
        hudService.registerHudUpdater("money", String.class, data -> mainHud.updateText("money", data));
        hudService.registerHudUpdater("rebirth", int.class, data -> mainHud.updateText("rebirth", String.valueOf(data)));
        hudService.registerHudUpdater("playtime", String.class, data -> topHud.updateText("playtime", data));
        hudService.registerHudUpdater("top", int.class, data -> topHud.updateText("top", String.valueOf(data)));
    }

    @Override
    public void onLoad() {
        super.onLoad();

        DraggableContainer draggableContainer = new DraggableContainer();
        draggableContainer.setSize(new V3(500, 500));
        draggableContainer.setOriginAndAlign(Relative.CENTER);

        for (int i = 0; i < 10; i++) {
            CarvedRectangle carvedRectangle = new CarvedRectangle()
                    .setSize(new V3(32, 23))
                    .setPos(new V3(ThreadLocalRandom.current().nextInt(0, 500), ThreadLocalRandom.current().nextInt(0, 500)));
            draggableContainer.addChild(carvedRectangle);
        }

        VerticalLayout layout = new VerticalLayout()
                .setColor(Palette.BLACK_62)
                .addChild(draggableContainer);

        Overlay.add(layout);
    }

}
