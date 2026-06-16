package dev.matswuuu.simulator.alien.egg.persistent;

import dev.matswuuu.simulator.alien.alien.persistent.AlienEvolutionDocument;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class GameEggDocument {

    private UUID id;
    private String name;
    private Set<StatDocument> stats;
    private Set<AlienEvolutionDocument> evolutions;

    public GameEggDocument from(GameEgg egg) {
        GameEggDocument document = new GameEggDocument();
        document.setId(egg.getId());
        document.setName(egg.getName());
        document.setStats(egg.getStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
        document.setEvolutions(egg.getEvolutions().stream()
                .map(AlienEvolutionDocument::from)
                .collect(Collectors.toSet()));
        return document;
    }

    public GameEgg to(GameEggDocument document) {
        GameEgg egg = new GameEgg();
        egg.setId(document.getId());
        egg.setName(document.getName());
        egg.setStats(document.getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
        egg.setEvolutions(document.getEvolutions().stream()
                .map(AlienEvolutionDocument::to)
                .toList());
        return egg;
    }

}
