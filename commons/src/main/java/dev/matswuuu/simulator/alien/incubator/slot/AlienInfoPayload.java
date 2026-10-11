package dev.matswuuu.simulator.alien.incubator.slot;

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

    private Collection<Evolite> displayEvolites;
    private Collection<Evolite> playerEvolites;
    private Map<Rarity, Collection<AlienEvolutionDefinition>> evolutions;
    private EvolutionSelector evolutionSelector;
    private EvolutionCleanser evolutionCleanser;

}
