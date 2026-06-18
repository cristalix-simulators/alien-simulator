package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.ModelDisplay;
import lombok.Data;

import java.time.Duration;
import java.util.*;

@Data
public class GameEgg implements IdentifiableGameObject, HasRarity {

    public static final String TYPE = "egg";

    private UUID id;
    private String name;
    private String displayName;
    private String description;
    private ModelDisplay modelDisplay;
    private Rarity rarity;
    private Duration growDuration;
    private StatRangeSet stats;
    private List<AlienEvolution> evolutions = Collections.emptyList();

    private long growStartTime;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public ModelDisplay getModelDisplay() {
        return modelDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    public long getGrowEndTime() {
        return getGrowStartTime() + getGrowDuration().toMillis();
    }

    public double getGrowProgress() {
        if (getGrowStartTime() <= 0) {
            return 0;
        }

        long elapsed = System.currentTimeMillis() - getGrowStartTime();
        double progress = (double) elapsed / getGrowDuration().toMillis();
        return Math.max(0, Math.min(1, progress));
    }

}
