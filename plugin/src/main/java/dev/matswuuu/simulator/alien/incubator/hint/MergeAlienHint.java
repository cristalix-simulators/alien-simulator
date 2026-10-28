package dev.matswuuu.simulator.alien.incubator.hint;

import dev.matswuuu.simulator.alien.incubator.MergeAlienHintData;
import dev.matswuuu.simulator.tutorial.hint.Hint;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint on a pair of mergeable factory aliens. The pair is selected on the client, see {@link MergeAlienHintData}.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MergeAlienHint extends Hint {

    public static final String TYPE = MergeAlienHintData.TYPE;

    private String mergeText;
    private String deselectText;

}
