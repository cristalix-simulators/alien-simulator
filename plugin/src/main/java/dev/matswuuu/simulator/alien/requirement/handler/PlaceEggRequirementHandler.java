package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.requirement.config.PlaceEggRequirement;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;

public class PlaceEggRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, PlaceEggRequirement> {

    @Override
    public BigNumber getRequired(PlaceEggRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 PlaceEggRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(AlienI18n.REQUIREMENT_PLACE_EGG))
                .build();
    }

}
