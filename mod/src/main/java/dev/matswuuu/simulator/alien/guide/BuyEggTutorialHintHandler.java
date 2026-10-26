package dev.matswuuu.simulator.alien.guide;

import com.google.gson.JsonObject;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.alien.visual.incubator.IncubatorSlotManager;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.xdark.clientapi.entity.EntityLiving;
import gg.cristalix.enginex.Enginex;

public class BuyEggTutorialHintHandler  {

//    public BuyEggTutorialHintHandler() {
//        super(new TutorialSequence("guide-buy-egg"));
//    }
//
//    public void start(JsonObject payload) {
//        tutorialSequence.clearHints();
//
//        Enginex.getWorld().getLoadedEntityList().stream()
//                .filter(entity -> entity.getEntityId() == payload.get("entityId").getAsInt())
//                .findFirst()
//                .ifPresent(entity -> {
//                    WorldHintElement hintElement = new WorldHintElement();
//                    hintElement.setTargetEntity((EntityLiving) entity);
//                    hintElement.getText()
//                            .setValue("Нажмите \uE3FF ПКМ по продавцу, чтобы открыть меню магазина с яйцами")
//                            .setClientAutoSkip(100);
//                    tutorialSequence.addHint(hintElement);
//                });
//
//        IncubatorSlotManager incubatorSlotManager = Mod.get().getBean(IncubatorSlotManager.class);
//        incubatorSlotManager.getSlot(true, false, false).ifPresent(slot -> {
//            WorldHintElement hintElement = new WorldHintElement();
//            hintElement.setTargetElement(slot);
//            hintElement.getText()
//                    .setValue("Нажмите \uE3FF ПКМ по продавцу, чтобы открыть меню с выбором яиц")
//                    .setClientAutoSkip(100);
//            tutorialSequence.addHint(hintElement);
//        });
//    }
//
//    public void showHint(String hintId) {
//
//    }
//
//    public void remove() {
//
//    }

}
