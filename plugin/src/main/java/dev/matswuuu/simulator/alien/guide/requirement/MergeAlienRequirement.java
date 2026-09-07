package dev.matswuuu.simulator.alien.guide.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class MergeAlienRequirement extends Requirement {

    public static final String QUANTITY = "quantity";

    @Valid
    private BigNumber quantity;

}
