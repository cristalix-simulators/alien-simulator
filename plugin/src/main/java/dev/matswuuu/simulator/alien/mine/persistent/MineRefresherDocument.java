package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.mine.MineRefresher;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class MineRefresherDocument extends GameObjectDocument<MineRefresher> {

    private BigNumberDocument quantity;

    @Override
    protected MineRefresher read() {
        return new MineRefresher();
    }

    @Override
    protected void write(MineRefresher object) {
        super.write(object);
        setQuantity(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(MineRefresher object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getQuantity()));
    }

}