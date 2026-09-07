package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.PlaceEggRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class PlaceEggRequirementHandler implements RequirementHandler<SimulatorPlayer, PlaceEggRequirement> {

    @Override
    public BigNumber getRequired(PlaceEggRequirement requirement) {
        return requirement.getQuantity() != null ? requirement.getQuantity() : new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(SimulatorPlayer target,
                                  PlaceEggRequirement requirement) {
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      PlaceEggRequirement requirement) {
        return Description.builder()
                .displayName("Поместите яйцо в инкубатор")
                .info("%s из %s".formatted(
                        getCompleted(target, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
