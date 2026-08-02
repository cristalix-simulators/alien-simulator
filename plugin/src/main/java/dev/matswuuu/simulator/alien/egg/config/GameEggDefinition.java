package dev.matswuuu.simulator.alien.egg.config;

import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.Collections;
import java.util.Set;

@Data
public class GameEggDefinition implements GameObjectDefinition<GameEgg>, HasRarityDefinition, HasStatsDefinition {

    @NotBlank
    private String name;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private ModelDisplay modelDisplay;
    @NotNull
    private Rarity rarity;
    @DurationMin
    private Duration growDuration;
    @NotNull
    private StatRangeSet statsRange;
    @NotBlank
    private String alienId;
    @NotNull
    private Set<String> evolutions = Collections.emptySet();
    @NotNull
    private IntRange skipGrowPrice;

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
    public Display getDisplay() {
        return modelDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public StatRangeSet getStats() {
        return statsRange;
    }

    @Override
    public boolean supports(GameObject object) {
        if (object.getClass() != GameEgg.class) {
            return false;
        }

        GameEgg gameEgg = (GameEgg) object;
        return GameObjectDefinition.super.supports(gameEgg);
    }

}
