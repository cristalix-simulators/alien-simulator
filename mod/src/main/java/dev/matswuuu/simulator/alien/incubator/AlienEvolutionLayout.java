package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;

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
        Text evolutionText = new Text(displayName);
        VerticalLayout layout = new VerticalLayout()
                .setInset(6)
                .setCarveSize(2)
                .setColor(Palette.RED)
                .addChild(evolutionText);
        Tooltip.add(layout, tooltipUpdater);
        return layout;
    }

    public void setEvolutionDefinitions(Collection<AlienEvolutionDefinition> evolutions) {
        getTitleElement()
                .setTitle("Возможные эволюции");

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
    }

}
