package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

public class GlossaryPreviewElement extends Button {

    public static final V3 PREVIEW_ELEMENT_SIZE = new V3(464 - 28 - 14, 68);

    @Getter
    private final ObjectData objectData;

    public GlossaryPreviewElement(ObjectData objectData) {
        this.objectData = objectData;

        GameObjectDefinition<?> definition = objectData.getDefinition();
        boolean available = objectData.isAvailable();

        CompoundDisplay display = new CompoundDisplay() // TODO: lock texture
                .setSize(new V3(48, 48))
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);

        Text nameText = new Text(available ? definition.getName() : "Недоступно")
                .setScale(1.16);
        Text locationText = new Text(available ? "" : "§7Марсианские руины");

        VerticalLayout layout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(display.getPosX() + display.getSizeX() + 14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(nameText, locationText);


        setButtonColor(HasRarityElement.COLOR);
        setSize(PREVIEW_ELEMENT_SIZE);
        addChild(display, layout);
    }

}
