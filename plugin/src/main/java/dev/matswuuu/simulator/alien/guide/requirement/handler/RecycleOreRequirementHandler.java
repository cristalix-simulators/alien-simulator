package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.RecycleOreRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class RecycleOreRequirementHandler implements RequirementHandler<SimulatorPlayer, RecycleOreRequirement> {

    @Override
    public BigNumber getRequired(RecycleOreRequirement requirement) {
        return requirement.getQuantity() != null ? requirement.getQuantity() : new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(SimulatorPlayer target,
                                  RecycleOreRequirement requirement) {
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      RecycleOreRequirement requirement) {
        return Description.builder()
                .displayName("Переработайте руду")
                .info("%s из %s".formatted(
                        getCompleted(target, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
