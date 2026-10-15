package dev.matswuuu.simulator.alien.egg.config;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Data
public class AlienEggDefinition implements GameObjectDefinition<AlienEgg>, HasRarityDefinition {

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
    @NotBlank
    private String alienId;
    @NotNull
    private Set<String> evolutions = Collections.emptySet();
    @NotNull
    private IntRange skipGrowPrice;
    /** World ids the egg may be placed in. An empty set allows every world. */
    @NotNull
    private Set<String> placementAllowedWorlds = Collections.emptySet();

    public boolean isPlacementAllowed(String worldId) {
        return placementAllowedWorlds.isEmpty() || placementAllowedWorlds.contains(worldId);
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
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarityDefinition.super.getExtraDescription());
        return extraDescription;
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
    public boolean supports(GameObject object) {
        if (object.getClass() != AlienEgg.class) {
            return false;
        }

        AlienEgg alienEgg = (AlienEgg) object;
        return GameObjectDefinition.super.supports(alienEgg);
    }

}
