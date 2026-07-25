package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.alien.admin.ModelPreviewer;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.AutoGrowerMenu;
import dev.matswuuu.simulator.alien.incubator.IncubatorEggInfoMenu;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotPlaceMenu;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.alien.player.inventory.AlienPage;
import dev.matswuuu.simulator.alien.player.inventory.OtherItemsPage;
import dev.matswuuu.simulator.alien.shop.*;
import dev.matswuuu.simulator.alien.visual.HoverBox;
import dev.matswuuu.simulator.alien.visual.recycler.OreRecyclerBar;
import dev.matswuuu.simulator.alien.visual.recycler.OreRecyclerBarManager;
import dev.matswuuu.simulator.alien.visual.tutorial.TutorialButtonManager;
import dev.matswuuu.simulator.alien.visual.donate.DonateButtonManager;
import dev.matswuuu.simulator.alien.visual.incubator.IncubatorSlotManager;
import dev.matswuuu.simulator.alien.visual.text.WorldTextManager;
import dev.matswuuu.simulator.alien.world.*;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.lootbox.*;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.TeleportWorldMenu;
import dev.matswuuu.simulator.world.WorldData;
import dev.xdark.clientapi.event.Event;
import dev.xdark.clientapi.event.chat.ChatSend;
import dev.xdark.clientapi.event.lifecycle.GameLoop;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.resource.Resource;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.RenderEngine;
import dev.xdark.clientapi.texture.Texture;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.model.type.UIBedrockModel;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import gg.cristalix.enginex.render.context.type.WorldPostContext;
import lombok.val;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AlienSimulatorMod extends SimulatorMod {

    @Override
    public String getBindCategory() {
        return "Alien Simulator";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new ModelPreviewer());
        registerBean(new ShopMenuManager());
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

        HudService hudService = getBean(HudService.class);
        MainHud mainHud = hudService.getMainHud()
                .addBindElement(OPEN_WORLD_TELEPORT, AlienTexture.WORLD_BIND)
                .addBindElement(OPEN_INVENTORY, AlienTexture.INVENTORY_BIND)
                .addValueElement(0, new ValueElement("ethereum", "\uE1CF", "Эфириум"))
                .addValueElement(0, new ValueElement("rebirth", "\uE0CE", "Перерождения"))
                .addValueElement(1, new ValueElement("money", "\uE108", "Деньги"));
        hudService.getTopHud()
                .addValueElements(
                        new ValueElement("played_time", "\uE0C3", "Время, проведенное в игре", true),
                        new ValueElement("top", "\uE120", "Ваше место в топе", true)
                );

        hudService.registerHudUpdater("ethereum", String.class, data -> mainHud.updateText("ethereum", data));
        hudService.registerHudUpdater("money", String.class, data -> mainHud.updateText("money", data));
        hudService.registerHudUpdater("rebirth", int.class, data -> mainHud.updateText("rebirth", String.valueOf(data)));

        Enginex.registerEvent(ChatSend.class, event -> {
            if (!event.getMessage().equals("1")) return;

//            val amounts = Arrays.asList(1, 3, 5);
//            val speeds = Arrays.asList(RollSpeed.DEFAULT, RollSpeed.FAST);
//
//            val rarityColors = new TreeMap<Double, Color>();
//            rarityColors.put(0.6, null);
//            rarityColors.put(0.4, Palette.GREEN_LIGHT);
//            rarityColors.put(0.25, Palette.BLUE);
//            rarityColors.put(0.1, Palette.PURPLE_LIGHT);
//            rarityColors.put(0.0, Palette.YELLOW_LIGHT);
//
//            LootBoxSettings settings = new LootBoxSettings()
//                    .setTitle("Лутбокс с косметикой")
//                    .setRollSpeeds(new HashSet<>(speeds))
//                    .setAmounts(new HashSet<>(amounts))
//                    .setCurrencyEmoji("\uE03D")
//                    .setRarityColorProvider((Function<RewardElement, Color>) lootBoxReward ->
//                            rarityColors.floorEntry(lootBoxReward.getProbability()).getValue());
//
//            Map<Integer, Double> priceMap = new HashMap<>();
//            priceMap.put(1, 10d);
//            priceMap.put(3, 30d);
//            priceMap.put(5, 50d);
//
//            val rewards = new HashSet<LootBoxReward>();
//            for (int i = 0; i < 35; i++) {
//                rewards.add(new RewardElement(String.valueOf(i), i / 100d));
//            }

//            val data = new LootBoxData()
//                    .setAvailableAmounts(new HashSet<>(amounts))
//                    .setAvailableSpeeds(new HashSet<>(speeds))
//                    .setPriceMap(priceMap)
//                    .setBalance(0)
//                    .setDiscount(0)
//                    .setRewards(rewards)
//                    .setRewardsCount(rewards.size());
//
//            LootBoxMenu menu = new AuraLootBoxMenu(settings, data);
//            menu.open();
        });

    }

}
