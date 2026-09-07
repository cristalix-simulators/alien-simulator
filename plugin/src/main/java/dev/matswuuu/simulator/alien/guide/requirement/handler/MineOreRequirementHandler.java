package dev.matswuuu.simulator.alien.guide.requirement.handler;

import dev.matswuuu.simulator.alien.guide.requirement.MineOreRequirement;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class MineOreRequirementHandler implements RequirementHandler<SimulatorPlayer, MineOreRequirement> {

    @Override
    public BigNumber getRequired(MineOreRequirement requirement) {
        return requirement.getQuantity() != null ? requirement.getQuantity() : new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(SimulatorPlayer target,
                                  MineOreRequirement requirement) {
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      MineOreRequirement requirement) {
        return Description.builder()
                .displayName("Добудьте руду")
                .info("%s из %s".formatted(
                        getCompleted(target, requirement).getFormatted(),
                        getRequired(requirement).getFormatted()))
                .build();
    }

}
