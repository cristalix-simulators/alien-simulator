package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.requirement.config.GrowAlienRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class GrowAlienRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, GrowAlienRequirement> {

    @Override
    public BigNumber getRequired(GrowAlienRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      GrowAlienRequirement requirement) {
        return Description.builder()
                .displayName("Вырастите любого пришельца")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
