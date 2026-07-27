package dev.matswuuu.simulator.alien.alien.persistent;

import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class AlienEvolutionDocument {

    private UUID id;
    private String name;
    private Set<StatDocument<?>> stats;

    public static AlienEvolutionDocument from(AlienEvolution evolution) {
        AlienEvolutionDocument document = new AlienEvolutionDocument();
        document.setId(evolution.getId());
        document.setName(evolution.getName());
        document.setStats(evolution.getStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
        return document;
    }

    public static AlienEvolution to(AlienEvolutionDocument document) {
        AlienEvolution alienEvolution = new AlienEvolution();
        alienEvolution.setId(document.getId());
        alienEvolution.setName(document.getName());
        alienEvolution.setStats(document.getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
        return alienEvolution;
    }

}
