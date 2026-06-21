package dev.matswuuu.simulator.alien.egg.persistent;

import dev.matswuuu.simulator.alien.alien.persistent.AlienEvolutionDocument;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class GameEggDocument extends IdentifiableGameObjectDocument<GameEgg> {

    private UUID id;
    private String name;
    private Set<AlienEvolutionDocument> evolutions;
    private long growMillis;

    @Override
    protected GameEgg read() {
        return new GameEgg();
    }

    @Override
    protected void write(GameEgg object) {
        super.write(object);
        setEvolutions(object.getEvolutions().stream()
                .map(AlienEvolutionDocument::from)
                .collect(Collectors.toSet()));
        setGrowMillis(object.getGrowMillis());
    }

    @Override
    protected void bind(GameEgg egg) {
        egg.setId(getId());
        egg.setName(getName());
        egg.setEvolutions(getEvolutions().stream()
                .map(AlienEvolutionDocument::to)
                .toList());
        egg.setGrowMillis(getGrowMillis());
    }

}
