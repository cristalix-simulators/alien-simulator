package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.requirement.config.GrowAlienRequirement;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;

public class GrowAlienRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, GrowAlienRequirement> {

    @Override
    public BigNumber getRequired(GrowAlienRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 GrowAlienRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(AlienI18n.REQUIREMENT_GROW_ALIEN))
                .build();
    }

}
