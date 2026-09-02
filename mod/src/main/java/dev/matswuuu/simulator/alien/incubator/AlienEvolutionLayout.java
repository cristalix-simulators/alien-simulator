package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.random.IntRange;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Collections;

public class AlienEvolutionLayout extends BlockElement<Flex> {

    public AlienEvolutionLayout(double maxWidth) {
        super(new Flex(LayoutPriority.HORIZONTAL, maxWidth));
        setMaxWidth(maxWidth);
        getContent()
                .setSpacing(8);
    }

    private AbstractElement<?> getEntry(String displayName, Runnable tooltipUpdater) {
        Button button = new Button(displayName)
                .setButtonColorInstant(ButtonColor.RED)
                .setCarveSize(2);
        button.setSize(new V3(6 + button.getTextElement().getScaledSizeX() + 6, 6 + 16 + 6));
        Tooltip.add(button, tooltipUpdater);
        return button;
    }

    public void setEvolutionDefinitions(Collection<AlienEvolutionDefinition> evolutions,
                                        IntRange evolutionRange) {
        getTitleElement()
                .setTitle(String.format("Возможные эволюции (от %s до %s)", evolutionRange.getMin(), evolutionRange.getMax()));

        Flex layout = getContent().clearChildren();
        for (AlienEvolutionDefinition evolution : evolutions) {
            layout.addChild(getEntry(evolution.getDisplayName(),
                    () -> Tooltip.update(evolution.getDisplayName(), evolution.getDisplayStats(), evolution.getDescription())));
        }
    }

    public void setEvolutions(Collection<AlienEvolution> evolutions) {
        getTitleElement()
                .setTitle("Эволюции");

        Flex layout = getContent().clearChildren();
        for (AlienEvolution evolution : evolutions) {
            layout.addChild(getEntry(evolution.getDisplayName(), () -> Tooltip.update(evolution)));
        }

        if (evolutions.isEmpty()) {
            Text text = new Text("Нет эволюций")
                    .setOriginAndAlign(Relative.CENTER);
            CarvedRectangle carvedRectangle = new CarvedRectangle()
                    .setColor(AbstractMenu.BACKGROUND_COLOR)
                    .setSize(new V3(titleElement.getMaxWidth(), 32))
                    .setOriginAndAlign(Relative.CENTER)
                    .addChild(text);
            layout.addChild(carvedRectangle);
        }
    }

}
