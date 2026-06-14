package dev.matswuuu.simulator.alien.world;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class DonateButtonData implements VisualObjectData {

    public static final String TYPE = "donate-button";

    private UUID id;
    private int price;
    private double discount;
    private double[] size;
    private double[] pos;
    private double[] rotation;
    private boolean purchased = true;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

}
