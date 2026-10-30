package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.alien.admin.ModelPreviewer;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.glossary.AlienGlossaryPage;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotHintData;
import dev.matswuuu.simulator.alien.incubator.MergeAlienHintData;
import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.inventory.AlienOtherItemsPage;
import dev.matswuuu.simulator.alien.player.inventory.AlienPage;
import dev.matswuuu.simulator.alien.player.inventory.AlienSettingsPage;
import dev.matswuuu.simulator.alien.player.inventory.EggPage;
import dev.matswuuu.simulator.alien.shop.EggInfoElement;
import dev.matswuuu.simulator.alien.visual.incubator.IncubatorSlotManager;
import dev.matswuuu.simulator.alien.visual.incubator.IncubatorSlotTutorialHintHandler;
import dev.matswuuu.simulator.alien.visual.incubator.MergeAlienTutorialHintHandler;
import dev.matswuuu.simulator.alien.visual.recycler.OreRecyclerBarManager;
import dev.matswuuu.simulator.alien.world.*;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.glossary.GlossaryMenuManager;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetDefinition;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.pet.PetService;
import dev.matswuuu.simulator.player.ExternalPage;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.StaticValueElement;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.matswuuu.simulator.shop.ShopMenu;
import dev.matswuuu.simulator.shop.ShopMenuManager;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.TutorialService;
import dev.matswuuu.simulator.tutorial.handler.UITutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.xdark.clientapi.event.chat.ChatSend;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.sound.SoundCategory;
import dev.xdark.clientapi.sound.SoundRequest;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.sound.SoundPlayer;

public class AlienSimulatorMod extends SimulatorMod {

    @Override
    public String getBindCategory() {
        return AlienI18n.BIND_CATEGORY;
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new PetService());
        registerBean(new ModelPreviewer());
        IncubatorSlotManager incubatorSlotManager = registerBean(new IncubatorSlotManager());
        OreRecyclerBarManager oreRecyclerBarManager = registerBean(new OreRecyclerBarManager());

        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
        GameObject.REGISTRY.registerSubtype(AlienEgg.TYPE, AlienEgg.class);
        GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
        GameObject.REGISTRY.registerSubtype(OrePickaxe.TYPE, OrePickaxe.class);
        GameObject.REGISTRY.registerSubtype(Ufo.TYPE, Ufo.class);
        GameObject.REGISTRY.registerSubtype(RawOreItem.TYPE, RawOreItem.class);
        GameObject.REGISTRY.registerSubtype(Evolite.TYPE, Evolite.class);
        GameObject.REGISTRY.registerSubtype(EvolutionCleanser.TYPE, EvolutionCleanser.class);
        GameObject.REGISTRY.registerSubtype(EvolutionSelector.TYPE, EvolutionSelector.class);
        GameObject.REGISTRY.registerSubtype(MineRefresher.TYPE, MineRefresher.class);

        GameObjectDefinition.REGISTRY.registerSubtype(Aura.TYPE, AuraDefinition.class);
        GameObjectDefinition.REGISTRY.registerSubtype(Pet.TYPE, PetDefinition.class);

        HintData.REGISTRY.registerSubtype(IncubatorSlotHintData.TYPE, IncubatorSlotHintData.class);
        HintData.REGISTRY.registerSubtype(MergeAlienHintData.TYPE, MergeAlienHintData.class);

        ShopMenuManager shopMenuManager = getBean(ShopMenuManager.class);
        ShopMenu shopMenu = shopMenuManager.getMenu();
        shopMenu.registerInfoElement(AlienEgg.TYPE, new EggInfoElement());

        VisualObjectService visualObjectService = getBean(VisualObjectService.class);
        visualObjectService.registerVisualType(IncubatorSlotData.TYPE, IncubatorSlotData.class);
        visualObjectService.registerVisualType(OreRecyclerBarData.TYPE, OreRecyclerBarData.class);
        visualObjectService.registerManager(incubatorSlotManager);
        visualObjectService.registerManager(oreRecyclerBarManager);

        TutorialService tutorialService = getBean(TutorialService.class);
        tutorialService.registerHintHandler(IncubatorSlotTutorialHintHandler.ID,
                new IncubatorSlotTutorialHintHandler(incubatorSlotManager));
        tutorialService.registerHintHandler(MergeAlienTutorialHintHandler.ID,
                new MergeAlienTutorialHintHandler(incubatorSlotManager));
        tutorialService.registerHintHandler("incubator-slot-place-menu",
                new UITutorialHintHandler(incubatorSlotManager::getPlaceMenu));
    }

    @Override
    public void init() {
        super.init();

        GlossaryMenuManager glossaryMenuManager = getBean(GlossaryMenuManager.class);
        glossaryMenuManager.getMenu().registerPage("alien", AlienGlossaryPage::new);

        InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();
        inventoryMenu.addPage(new AlienPage(inventoryMenu));
        inventoryMenu.addPage(new EggPage(inventoryMenu));
        inventoryMenu.addPage(new PetPage(inventoryMenu));
        inventoryMenu.addPage(new AuraPage(inventoryMenu));
        inventoryMenu.addPage(new AlienOtherItemsPage(inventoryMenu));
        inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));
        inventoryMenu.addPage(new AlienSettingsPage(inventoryMenu));
        inventoryMenu.addPage(ExternalPage.BATTLE_PASS.apply(inventoryMenu));

        HudService hudService = getBean(HudService.class);
        TutorialService tutorialService = getBean(TutorialService.class);
        initMainHud(hudService, tutorialService);
        initTopHud(hudService);
    }

    private void initMainHud(HudService hudService, TutorialService tutorialService) {
        ValueElement<Object> ethereumElement = new StaticValueElement<>("ethereum", "\uE1CF", AlienI18n.HUD_ETHEREUM);
        ValueElement<Object> moneyElement = new StaticValueElement<>("money", "\uE108", AlienI18n.HUD_MONEY);
        ValueElement<Object> rebirthElement = new StaticValueElement<>("rebirth", "\uE0CE", AlienI18n.HUD_REBIRTHS);

        MainHud mainHud = hudService.getMainHud()
                .addBindElement(OPEN_WORLD_TELEPORT, SimulatorTexture.WORLD_BIND)
                .addBindElement(OPEN_INVENTORY, SimulatorTexture.INVENTORY_BIND)
                .addValueElement(0, ethereumElement)
                .addValueElement(0, rebirthElement)
                .addValueElement(1, moneyElement);

        UIHintElement ethereumHint = new UIHintElement("ethereum")
                .setText(AlienI18n.HUD_HINT_ETHEREUM)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(ethereumElement.asElement());
        UIHintElement moneyHint = new UIHintElement("money")
                .setText(AlienI18n.HUD_HINT_MONEY)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(moneyElement.asElement());
        UIHintElement rebirthHint = new UIHintElement("rebirth")
                .setText(AlienI18n.HUD_HINT_REBIRTH)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(rebirthElement.asElement());
        UIHintElement inventoryBindHint = new UIHintElement("inventory-bind")
                .setText(AlienI18n.HUD_HINT_INVENTORY_BIND)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(mainHud.getBind2());
        UIHintElement worldBindHint = new UIHintElement("world-bind")
                .setText(AlienI18n.HUD_HINT_WORLD_BIND)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT)
                .follow(mainHud.getBind1());
        Overlay.add(ethereumHint, moneyHint, rebirthHint, inventoryBindHint, worldBindHint);

        TutorialSequence sequence = new TutorialSequence("alien.main-hud-currency");
        sequence.addHint(ethereumHint, moneyHint, rebirthHint, inventoryBindHint, worldBindHint);
        mainHud.addTutorialSequence(sequence);

        tutorialService.registerHintHandler("main-hud", new UITutorialHintHandler(hudService::getMainHud));

        hudService.registerHudUpdater("ethereum", BigNumber.class,
                data -> mainHud.updateText("ethereum", ValueElement.NUMBER.apply(data)));
        hudService.registerHudUpdater("money", BigNumber.class,
                data -> mainHud.updateText("money", data, ValueElement.NUMBER, ValueElement.NUMBER_DIFF));
        hudService.registerHudUpdater("rebirth", int.class, data -> mainHud.updateText("rebirth", String.valueOf(data)));
    }

    private void initTopHud(HudService hudService) {
        TopHud topHud = hudService.getTopHud()
                .addValueElements(
                        new StaticValueElement<>("playtime", "\uE0C3", AlienI18n.HUD_PLAYTIME, true),
                        new StaticValueElement<>("top", "\uE120", AlienI18n.HUD_TOP, true)
                )
                .addValueElements(
                        new StaticValueElement<>("location", "\uE1F0", AlienI18n.HUD_LOCATION, true)
                );

        hudService.registerHudUpdater("playtime", String.class, data -> topHud.updateText("playtime", data));
        hudService.registerHudUpdater("top", String.class, data -> topHud.updateText("top", data));
        hudService.registerHudUpdater("location", String.class, data -> topHud.updateText("location", data));
    }

}
