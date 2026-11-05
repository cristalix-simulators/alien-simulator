package dev.matswuuu.simulator.alien.incubator.slot;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Data;

import java.util.Collection;
import java.util.Map;

@Data
public class AlienInfoPayload {

    public static final String REQUEST = "sim:al-info-req";
    public static final String RESPONSE = "sim:al-info-res";

    @SerializedName("displayEvolites")
    private Collection<Evolite> displayEvolites;
    @SerializedName("playerEvolites")
    private Collection<Evolite> playerEvolites;
    @SerializedName("evolutions")
    private Map<Rarity, Collection<AlienEvolutionDefinition>> evolutions;
    @SerializedName("evolutionSelector")
    private EvolutionSelector evolutionSelector;
    @SerializedName("evolutionCleanser")
    private EvolutionCleanser evolutionCleanser;

}
