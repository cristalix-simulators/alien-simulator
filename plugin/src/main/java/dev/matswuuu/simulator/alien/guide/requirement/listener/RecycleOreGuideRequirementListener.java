package dev.matswuuu.simulator.alien.guide.requirement.listener;

import dev.matswuuu.simulator.alien.guide.requirement.RecycleOreRequirement;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.config.Requirement;

public class RecycleOreGuideRequirementListener implements RequirementListener<SimulatorPlayer> {

    private final GuideService guideService;

    public RecycleOreGuideRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(SimulatorPlayer target, Class<? extends Requirement> targetRequirement, Context context) {
        if (targetRequirement != RecycleOreRequirement.class) {
            return;
        }
        BigNumber quantity = context.getData(RecycleOreRequirement.QUANTITY);
        if (quantity == null) {
            return;
        }

        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof RecycleOreRequirement recycleRequirement)) continue;

                guideState.addProgress(recycleRequirement.getId(), quantity);
            }
        });
    }

}
