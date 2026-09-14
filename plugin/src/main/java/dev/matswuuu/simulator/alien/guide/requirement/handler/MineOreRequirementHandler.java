package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.MineOreRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class MineOreRequirementHandler implements RequirementHandler<PlayerRequirementContext, MineOreRequirement> {

    @Override
    public BigNumber getRequired(MineOreRequirement requirement) {
        return requirement.getQuantity();
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  MineOreRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      MineOreRequirement requirement) {
        return Description.builder()
                .displayName("Добудьте руду")
                .info("%s из %s".formatted(
                        getCompleted(context, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
