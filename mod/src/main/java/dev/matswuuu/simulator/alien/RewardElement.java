package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.lootbox.LootBoxReward;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.val;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class RewardElement implements LootBoxReward {

    String id;
    double probability;

    @Override
    public String getId() {
        return id;
    }

    @Override
    public double getProbability() {
        return probability;
    }

    @Override
    public AbstractElement<?> getDisplayElement() {
        return new CarvedRectangle();
//        if (itemProperties instanceof TagProperties) {
//            val tag = (TagProperties) itemProperties;
//            val emoji = tag.getEmoji();
//            return new Text(emoji)
//                    .setScale(2.5)
//                    .setPosX(emoji.length() == 1 ? 4 : 6);
//        } else if (itemProperties instanceof AuraProperties) {
//            val aura = (AuraProperties) itemProperties;
//            val image = new Image();
//            ImageUtil.setTexture(image, aura.getImagePath());
//            return image;
//        }
//
//        throw new IllegalStateException("Unknown cosmetics type: " + itemProperties.getClass().getName());
    }

}
