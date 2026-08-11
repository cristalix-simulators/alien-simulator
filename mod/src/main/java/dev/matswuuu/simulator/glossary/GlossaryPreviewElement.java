package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.rare.Rarity;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

public class GlossaryPreviewElement extends Button {

    public static final V3 PREVIEW_ELEMENT_SIZE = new V3(464 - 28 - 14, 68);

    @Getter
    private final ObjectData objectData;

    public GlossaryPreviewElement(ObjectData objectData) {
        this.objectData = objectData;
        boolean available = objectData.isAvailable();

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(48, 48))
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);
        if (available) {
            display.apply(objectData.getDisplay());
        } else {
            display.setTexture(SimulatorTexture.LOCK);
        }

        String location = objectData.getLocation() == null ? "" : objectData.getLocation();
        Text nameText = new Text(available ? objectData.getDisplayName() : "Недоступно")
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.16);
        Text locationText = new Text(available ? "§7" + location : "");

        Rarity rarity = objectData.getRarity();
        if (rarity != null) {
            Color rarityColor = HasRarityElement.fromRarity(rarity);
            Image backgroundImage = new Image(SimulatorTexture.BACKGROUND_2)
                    .setColor(rarityColor == null ? null : rarityColor.alpha(0.62))
                    .setSize(new V3(101, 40).multiply(4))
                    .setPos(new V3(-28, 14))
                    .setOrigin(Relative.CENTER)
                    .setAlign(Relative.RIGHT);
            Mask imageMask = new Mask()
                    .setSize(PREVIEW_ELEMENT_SIZE)
                    .addChild(backgroundImage);
            addChild(imageMask);
        }

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(display.getPosX() + display.getSizeX() + 14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(nameText, locationText);

        setButtonColor(HasRarityElement.COLOR);
        setSize(PREVIEW_ELEMENT_SIZE);
        addChild(display, layout);
    }

    @Override
    public Button setActiveInstant(boolean isActive) {
        Animation.stop(this, "change_color");
        setOutlineColor(null);
        return super.setActiveInstant(isActive);
    }

}
