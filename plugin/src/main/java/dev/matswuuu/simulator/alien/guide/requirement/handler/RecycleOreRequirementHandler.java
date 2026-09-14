package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.RecycleOreRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class RecycleOreRequirementHandler implements RequirementHandler<PlayerRequirementContext, RecycleOreRequirement> {

    @Override
    public BigNumber getRequired(RecycleOreRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  RecycleOreRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      RecycleOreRequirement requirement) {
        return Description.builder()
                .displayName("Переработайте руду")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
