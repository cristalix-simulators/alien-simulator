package dev.matswuuu.simulator.alien.requirement.handler;

import dev.matswuuu.simulator.alien.requirement.config.PlaceEggRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class PlaceEggRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, PlaceEggRequirement> {

    @Override
    public BigNumber getRequired(PlaceEggRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      PlaceEggRequirement requirement) {
        return Description.builder()
                .displayName("Поместите яйцо в инкубатор")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
