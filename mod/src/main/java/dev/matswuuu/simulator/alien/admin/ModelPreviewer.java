package dev.matswuuu.simulator.alien.admin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.matswuuu.message.JsonUtils;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityArmorStand;
import dev.xdark.clientapi.entity.EntityProvider;
import dev.xdark.clientapi.entity.FakeEntityArmorStand;
import dev.xdark.clientapi.event.chat.ChatSend;
import dev.xdark.clientapi.event.render.EntitiesRenderPre;
import dev.xdark.clientapi.event.render.EntityRender;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.bedrock.BedrockRenderContext;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.ContextManager;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.Map;
import java.util.Set;

public class ModelPreviewer implements Bean {

    private static final String PREFIX = ".";
    private FakeEntityArmorStand entity;
    private ModelDisplay modelDisplay;
    private WorldBedrockModel bbModel;

    @Override
    public void init() {
        Enginex.registerEvent(ChatSend.class, event -> {
            String message = event.getMessage();
            if (!message.startsWith(PREFIX)) return;

            String[] parts = message.split(" ");
            String commandName = parts[0].substring(1);

            try {
                switch (commandName) {
                    case "help":
                        event.setCancelled(true);
                        printHelp();
                        break;
                    case "spawn":
                        event.setCancelled(true);
                        String path = parts[1];
                        spawnModel(path);
                        break;
                    case "texture":
                        event.setCancelled(true);
                        String texture = parts[1];
                        setTexture(texture);
                        break;
                    case "animation":
                        event.setCancelled(true);
                        String animation = parts[1];
                        setAnimation(animation);
                        break;
                    case "rotation":
                        event.setCancelled(true);
                        double x = Double.parseDouble(parts[1]);
                        double y = Double.parseDouble(parts[2]);
                        double z = Double.parseDouble(parts[3]);
                        setRotation(x, y, z);
                        break;
                    case "scale":
                        event.setCancelled(true);
                        double scale = Double.parseDouble(parts[1]);
                        setScale(scale);
                        break;
                    case "info":
                        event.setCancelled(true);
                        printModelInfo();
                        break;
                }
            } catch (Exception e) {
                Enginex.sendChatMessage(e.getMessage());
            }
        });
    }

    private void spawnModel(String path) {
        if (entity != null) {
            entity.remove();
//            Enginex.getWorld().removeEntity(entity);
        }
        if (bbModel != null) {
            WorldContext.remove(bbModel);
        }

        MutableV3 pos = Enginex.getGameSettings().getInterpolatedPlayerPos();

        entity = Enginex.getClientApi().entityProvider().newFakeArmorStand(Enginex.getWorld());
        entity.setSize(5, 5);
        bbModel = new WorldBedrockModel(path);
        bbModel.setPos(new V3(pos).add(5, 0, 5));

        modelDisplay = new ModelDisplay();
        modelDisplay.setPath(path);
        entity.teleport(pos.getX(), pos.getY(), pos.getZ());
        entity.updateCustomNbt(nbt -> nbt.put("bedrockModel2", path));
//        Enginex.getWorld().spawnEntity(entity);

        WorldContext.add(bbModel);
    }

    private void setTexture(String texture) {
        entity.updateCustomNbt(nbt -> nbt.put("bedrockTexture", texture));
        bbModel.setTexture(texture);
        modelDisplay.setTexturePath(texture);
    }

    private void setAnimation(String animation) {
        entity.updateCustomNbt(nbt -> nbt.put("animation", animation));
        bbModel.setAnimation(animation);
        modelDisplay.setAnimation(animation);
    }

    private void setRotation(double x, double y, double z) {
        entity.setYaw((float) x - 180);
        entity.setPitch((float) y - 180);
        bbModel.setRotation(new V3(x, y, z));
        modelDisplay.setRotation(new double[]{x, y, z});
    }

    private void setScale(double scale) {
        entity.scale(scale, scale, scale);
        bbModel.setScale(scale);
        modelDisplay.setScale((float) scale);
    }

    private void printHelp() {
        Enginex.sendChatMessage(PREFIX + "§aspawn§7 <path> - заспавнить модель");
        Enginex.sendChatMessage(PREFIX + "§atexture§7 <path> - изменить текстуру");
        Enginex.sendChatMessage(PREFIX + "§aanimation§7 <animationId> - изменить анимацию");
        Enginex.sendChatMessage(PREFIX + "§arotation§7 <x> <y> <z> - изменить поворот");
        Enginex.sendChatMessage(PREFIX + "§ascale§7 <scale> - изменить масштаб");
        Enginex.sendChatMessage(PREFIX + "§ainfo§7 - вывести информацию о моделе в JSON формате");
        Enginex.sendChatMessage(PREFIX + "§ahelp§7 - помогите мне!");
    }

    private void printModelInfo() {
        JsonObject json = new JsonObject();
        json.addProperty("path", modelDisplay.getPath());
        json.addProperty("texturePath", modelDisplay.getTexturePath());
        json.addProperty("animation", modelDisplay.getAnimation());
        json.addProperty("scale", modelDisplay.getScale());

        JsonArray rotation = new JsonArray();
        double[] r = modelDisplay.getRotation();
        rotation.add(r.length > 0 ? r[0] : 0);
        rotation.add(r.length > 1 ? r[1] : 0);
        rotation.add(r.length > 2 ? r[2] : 0);
        json.add("rotation", rotation);

        String prettyJson = JsonUtils.PRETTY_GSON.toJson(json);

        for (String s : prettyJson.split("\n")) {
            Enginex.sendChatMessage("§k" + s);
        }
        Enginex.log("\n"  + prettyJson + "\n");
    }

}
