package dev.matswuuu.simulator.alien.requirement.listener;

import dev.matswuuu.simulator.alien.requirement.config.MergeAlienRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

public class MergeAlienGuideRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    protected MergeAlienGuideRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        return requirement instanceof MergeAlienRequirement;
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(MergeAlienRequirement.QUANTITY);
    }

}
