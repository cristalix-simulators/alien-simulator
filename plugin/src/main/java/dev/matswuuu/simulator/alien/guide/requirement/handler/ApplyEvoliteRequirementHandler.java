package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.ApplyEvoliteRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class ApplyEvoliteRequirementHandler implements RequirementHandler<PlayerRequirementContext, ApplyEvoliteRequirement> {

    @Override
    public BigNumber getRequired(ApplyEvoliteRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  ApplyEvoliteRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      ApplyEvoliteRequirement requirement) {
        return Description.builder()
                .displayName("Примените эволит")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
