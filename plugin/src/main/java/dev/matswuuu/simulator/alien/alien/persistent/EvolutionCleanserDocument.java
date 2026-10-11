package dev.matswuuu.simulator.alien.alien.persistent;

import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EvolutionCleanserDocument extends GameObjectDocument<EvolutionCleanser> {

    private BigNumberDocument quantity;

    @Override
    protected EvolutionCleanser read() {
        return new EvolutionCleanser();
    }

    @Override
    protected void write(EvolutionCleanser object) {
        super.write(object);
        setQuantity(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(EvolutionCleanser object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getQuantity()));
    }

}