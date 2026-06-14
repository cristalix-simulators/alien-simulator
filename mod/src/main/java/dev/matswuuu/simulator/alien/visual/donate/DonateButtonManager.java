package dev.matswuuu.simulator.alien.visual.donate;

import dev.matswuuu.simulator.alien.world.DonateButtonData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DonateButtonManager implements VisualManager<DonateButtonData, DonateButton> {

    private Map<UUID, DonateButton> buttons = new HashMap<>();

    @Override
    public String getType() {
        return DonateButtonData.TYPE;
    }

    @Override
    public DonateButton getVisualObject(UUID id) {
        return buttons.get(id);
    }

    @Override
    public void add(DonateButtonData visualData) {
        DonateButton donateButton = new DonateButton(visualData.getId());
        update(donateButton, visualData);

        buttons.put(visualData.getId(), donateButton);
        WorldContext.add(donateButton);
    }

    @Override
    public void remove(DonateButton visualObject) {
        DonateButton donateButton = buttons.remove(visualObject.getId());
        WorldContext.remove(donateButton);
    }

    @Override
    public void update(DonateButton visualObject, DonateButtonData visualData) {
        visualObject.applyData(visualData);
    }

}
