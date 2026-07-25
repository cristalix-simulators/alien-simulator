package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.mine.ufo.ServerUfo;
import dev.matswuuu.simulator.alien.ore.Ufo;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class UfoDocument extends GameObjectDocument<ServerUfo> {

    @Override
    protected ServerUfo read() {
        return new ServerUfo();
    }

    @Override
    protected void write(ServerUfo object) {
        super.write(object);
    }

    @Override
    protected void bind(ServerUfo object) {
        object.setName(getName());
    }

}
