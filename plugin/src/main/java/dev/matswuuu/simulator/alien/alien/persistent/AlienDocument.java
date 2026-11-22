package dev.matswuuu.simulator.alien.alien.persistent;

import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlienDocument extends IdentifiableGameObjectDocument<Alien> {

    private Set<AlienEvolutionDocument> evolutions = Collections.emptySet();
    private Set<StatDocument<?>> stats = Collections.emptySet();
    private int tier;
    private boolean locked;

    @Override
    protected Alien read() {
        return new Alien();
    }

    @Override
    protected void write(Alien object) {
        super.write(object);
        setEvolutions(object.getEvolutions().stream()
                .map(AlienEvolutionDocument::from)
                .collect(Collectors.toSet()));
        setStats(object.getRawStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
        setTier(object.getTier());
        setLocked(object.isLocked());
    }

    @Override
    protected void bind(Alien object) {
        object.setId(getId());
        object.setName(getName());
        object.setEvolutions(getEvolutions().stream()
                .map(AlienEvolutionDocument::to)
                .collect(Collectors.toSet()));
        object.setRawStats(getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
        object.setTier(getTier());
        object.setLocked(isLocked());
    }

}
