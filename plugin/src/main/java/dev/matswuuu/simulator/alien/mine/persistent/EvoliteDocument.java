package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EvoliteDocument extends GameObjectDocument<Evolite> {

    @Override
    protected Evolite read() {
        return new Evolite();
    }

    @Override
    protected void write(Evolite object) {
        super.write(object);
    }

    @Override
    protected void bind(Evolite object) {
        object.setName(getName());
    }

}
