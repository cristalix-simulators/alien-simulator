package dev.matswuuu.simulator.alien.alien.persistent;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class AlienEvolutionDocument {

    private UUID id;
    private String name;
    private Set<StatDocument<?>> stats = Collections.emptySet();
    private int tier;

    public static AlienEvolutionDocument from(AlienEvolution evolution) {
        AlienEvolutionDocument document = new AlienEvolutionDocument();
        document.setId(evolution.getId());
        document.setName(evolution.getName());
        document.setStats(evolution.getRawStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
        document.setTier(evolution.getTier());
        return document;
    }

    public static AlienEvolution to(AlienEvolutionDocument document) {
        AlienEvolution alienEvolution = new AlienEvolution();
        alienEvolution.setId(document.getId());
        alienEvolution.setName(document.getName());
        alienEvolution.setRawStats(document.getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
        alienEvolution.setTier(document.getTier());
        return alienEvolution;
    }

}
