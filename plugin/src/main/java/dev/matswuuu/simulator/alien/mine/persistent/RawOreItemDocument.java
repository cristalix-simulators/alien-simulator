package dev.matswuuu.simulator.alien.mine.persistent;

import dev.matswuuu.simulator.alien.ore.RawOreItem;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class RawOreItemDocument extends GameObjectDocument<RawOreItem> {

    private BigNumberDocument amount;

    @Override
    protected RawOreItem read() {
        return new RawOreItem();
    }

    @Override
    protected void write(RawOreItem object) {
        super.write(object);
        setAmount(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(RawOreItem object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getAmount()));
    }
}
