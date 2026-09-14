package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.MergeAlienRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class MergeAlienRequirementHandler implements RequirementHandler<PlayerRequirementContext, MergeAlienRequirement> {

    @Override
    public BigNumber getRequired(MergeAlienRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  MergeAlienRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      MergeAlienRequirement requirement) {
        return Description.builder()
                .displayName("Скрестите пришельцев")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
