package dev.matswuuu.simulator.alien.incubator.hint;

import dev.matswuuu.simulator.alien.incubator.IncubatorSlotHintData;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.resolver.HintTargetResolver;
import org.bukkit.World;

import java.util.Collection;
import java.util.Set;

public class IncubatorSlotHintTargetResolver implements HintTargetResolver<IncubatorSlotHint> {

    @Override
    public Collection<? extends HintData> resolveTargets(World world, IncubatorSlotHint hint) {
        IncubatorSlotHintData data = new IncubatorSlotHintData();
        data.setEmpty(hint.isEmpty());
        data.setSlotType(hint.getSlotType());
        data.setAnyIfNotFound(hint.isAnyIfNotFound());
        return Set.of(data);
    }

}
