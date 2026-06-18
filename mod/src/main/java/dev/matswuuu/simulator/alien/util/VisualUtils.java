package dev.matswuuu.simulator.alien.util;

import dev.xdark.clientapi.entity.Entity;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.experimental.UtilityClass;

@UtilityClass
public class VisualUtils {

    public void registerRotation(AbstractElement<?> element) {
        element.registerEvent(PreTransformEvent.class, event -> {
            Entity renderViewEntity = Enginex.getMinecraft().getRenderViewEntity();
            MutableV3 rotation = new MutableV3(
                    -renderViewEntity.getPrevRotationPitch(),
                    renderViewEntity.getPrevRotationYaw()
            );
            if (Enginex.getGameSettings().isPlayerInThirdPersonView()) {
                rotation.add(0, 180, 0).multiply(-1, 1, 1);
            }
            element.setRotation(new V3(rotation));
        });
    }

    public String formatPrice(int price, double discount) {
        if (discount > 0) {
            int discountPrice = price - (int) (price * discount);
            return String.format("§7§m%s§r %s\uE03A", price, discountPrice);
        } else {
            return String.format("%s\uE03A", price);
        }
    }

}
