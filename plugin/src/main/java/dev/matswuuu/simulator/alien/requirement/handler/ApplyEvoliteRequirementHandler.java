package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.requirement.config.ApplyEvoliteRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class ApplyEvoliteRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, ApplyEvoliteRequirement> {

    @Override
    public BigNumber getRequired(ApplyEvoliteRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      ApplyEvoliteRequirement requirement) {
        return Description.builder()
                .displayName("Примените эволит")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
