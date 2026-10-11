package dev.matswuuu.simulator.alien.requirement.listener;

import dev.matswuuu.simulator.alien.requirement.config.PlaceEggRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

public class PlaceEggGuideRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    protected PlaceEggGuideRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        return requirement instanceof PlaceEggRequirement;
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(PlaceEggRequirement.QUANTITY);
    }

}
