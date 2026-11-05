package dev.matswuuu.simulator.alien.alien.config;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStatsDefinition;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AlienEvolutionDefinition implements GameObjectDefinition<AlienEvolution>, HasRarityDefinition, HasStatsDefinition {

    @NotBlank
    @SerializedName("name")
    private String name;
    @NotBlank
    @SerializedName("displayName")
    private String displayName;
    @NotNull
    @SerializedName("stats")
    private StatRangeSet stats;
    @NotNull
    @SerializedName("rarity")
    private Rarity rarity;

    @Min(0)
    @SerializedName("probability")
    private double probability;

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
        return "";
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarityDefinition.super.getExtraDescription());
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

}
