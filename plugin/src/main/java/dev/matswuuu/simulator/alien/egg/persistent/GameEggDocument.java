package dev.matswuuu.simulator.alien.egg.persistent;

import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class GameEggDocument extends IdentifiableGameObjectDocument<AlienEgg> {

    private UUID id;
    private String name;
    private long growMillis;

    @Override
    protected AlienEgg read() {
        return new AlienEgg();
    }

    @Override
    protected void write(AlienEgg object) {
        super.write(object);
        setGrowMillis(object.getGrowMillis());
    }

    @Override
    protected void bind(AlienEgg egg) {
        egg.setId(getId());
        egg.setName(getName());
        egg.setGrowMillis(getGrowMillis());
    }

}
