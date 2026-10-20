package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.i18n.SimulatorI18n;
import dev.matswuuu.simulator.alien.requirement.config.MergeAlienRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;

public class MergeAlienRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, MergeAlienRequirement> {

    @Override
    public BigNumber getRequired(MergeAlienRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                      MergeAlienRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_MERGE_ALIENS))
                .build();
    }

}
