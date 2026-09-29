package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.requirement.config.MineOreRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class MineOreRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, MineOreRequirement> {

    @Override
    public BigNumber getRequired(MineOreRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      MineOreRequirement requirement) {
        return Description.builder()
                .displayName("Добудьте руду")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
