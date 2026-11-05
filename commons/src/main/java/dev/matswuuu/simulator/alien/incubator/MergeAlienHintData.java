package dev.matswuuu.simulator.alien.incubator;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint guiding a manual merge of two factory aliens. The client picks a pair of mergeable aliens
 * (same name, rarity and tier) itself and moves the hint as the player selects them.
 * <p>
 * {@link #getText()} is shown on the alien to select first.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MergeAlienHintData extends HintData {

    public static final String TYPE = "merge-alien";

    /**
     * Shown on the alien to merge the selected one with. Falls back to the text.
     */
    @SerializedName("mergeText")
    private String mergeText;
    /**
     * Shown on the selected alien when no other alien can be merged with it. Falls back to the text.
     */
    @SerializedName("deselectText")
    private String deselectText;

}
