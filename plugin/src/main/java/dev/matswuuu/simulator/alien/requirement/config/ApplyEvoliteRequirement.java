package dev.matswuuu.simulator.alien.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ApplyEvoliteRequirement extends Requirement {

    /**
     * Key this requirement uses in the {@link dev.matswuuu.simulator.requirement.listener.RequirementListener.Context}
     * of a completion event. It has to be unique per requirement type: a listener only looks at its
     * own key, and every listener is invoked for every event, so a shared key would let one alien
     * action advance - or be advanced by - the other alien requirement types and by unrelated core
     * events such as a shop purchase, which also reports {@code quantity}.
     */
    public static final String QUANTITY = "applyEvoliteQuantity";

    @Valid
    private BigNumber quantity;

}
