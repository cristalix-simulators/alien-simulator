package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.requirement.config.MergeAlienRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class MergeAlienRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, MergeAlienRequirement> {

    @Override
    public BigNumber getRequired(MergeAlienRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      MergeAlienRequirement requirement) {
        return Description.builder()
                .displayName("Скрестите пришельцев")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
