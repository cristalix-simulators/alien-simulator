package dev.matswuuu.simulator.alien.alien.persistent;

import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EvolutionSelectorDocument extends GameObjectDocument<EvolutionSelector> {

    private BigNumberDocument quantity;

    @Override
    protected EvolutionSelector read() {
        return new EvolutionSelector();
    }

    @Override
    protected void write(EvolutionSelector object) {
        super.write(object);
        setQuantity(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(EvolutionSelector object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getQuantity()));
    }

}