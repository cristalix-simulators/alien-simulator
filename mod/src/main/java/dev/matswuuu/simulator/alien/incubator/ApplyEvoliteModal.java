package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.element.menu.AbstractModal;
import gg.cristalix.enginex.element.Text;

public class ApplyEvoliteModal extends AbstractModal {

    private final Text descriptionText;

    public ApplyEvoliteModal() {
        this.descriptionText = new Text();
        setHeader("Эволит");
    }

}
