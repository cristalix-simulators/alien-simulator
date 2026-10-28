package dev.matswuuu.simulator.alien.incubator.hint;

import dev.matswuuu.simulator.alien.incubator.MergeAlienHintData;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.resolver.HintTargetResolver;
import org.bukkit.World;

import java.util.Collection;
import java.util.Set;

public class MergeAlienHintTargetResolver implements HintTargetResolver<MergeAlienHint> {

    @Override
    public Collection<? extends HintData> resolveTargets(World world, MergeAlienHint hint) {
        MergeAlienHintData data = new MergeAlienHintData();
        data.setMergeText(hint.getMergeText());
        data.setDeselectText(hint.getDeselectText());
        return Set.of(data);
    }

}
