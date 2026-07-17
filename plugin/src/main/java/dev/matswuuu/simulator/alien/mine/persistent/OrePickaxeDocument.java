package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class OrePickaxeDocument extends GameObjectDocument<OrePickaxe> {

    @Override
    protected OrePickaxe read() {
        return new OrePickaxe();
    }

    @Override
    protected void write(OrePickaxe object) {
        super.write(object);
    }

    @Override
    protected void bind(OrePickaxe object) {
        object.setName(getName());
    }

}
