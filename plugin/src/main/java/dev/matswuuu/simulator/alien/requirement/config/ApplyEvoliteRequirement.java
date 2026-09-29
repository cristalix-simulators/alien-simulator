package dev.matswuuu.simulator.alien.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ApplyEvoliteRequirement extends Requirement {

    public static final String QUANTITY = "quantity";

    @Valid
    private BigNumber quantity;

}
