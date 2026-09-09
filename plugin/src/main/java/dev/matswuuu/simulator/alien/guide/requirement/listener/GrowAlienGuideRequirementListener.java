package dev.matswuuu.simulator.alien.guide.requirement.listener;

import dev.matswuuu.simulator.alien.guide.requirement.GrowAlienRequirement;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.config.Requirement;

public class GrowAlienGuideRequirementListener implements RequirementListener<SimulatorPlayer> {

    private final GuideService guideService;

    public GrowAlienGuideRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(SimulatorPlayer target, Class<? extends Requirement> targetRequirement, Context context) {
        if (targetRequirement != GrowAlienRequirement.class) {
            return;
        }
        BigNumber quantity = context.getData(GrowAlienRequirement.QUANTITY);
        if (quantity == null) {
            return;
        }

        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof GrowAlienRequirement growRequirement)) continue;

                guideState.addProgress(growRequirement.getId(), quantity);
            }
        });
    }

}
