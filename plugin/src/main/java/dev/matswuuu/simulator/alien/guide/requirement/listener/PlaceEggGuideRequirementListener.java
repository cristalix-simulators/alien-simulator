package dev.matswuuu.simulator.alien.guide.requirement.listener;

import dev.matswuuu.simulator.alien.guide.requirement.PlaceEggRequirement;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;

public class PlaceEggGuideRequirementListener implements RequirementListener<PlayerRequirementContext> {

    private final GuideService guideService;

    public PlaceEggGuideRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(PlayerRequirementContext context, Class<? extends Requirement> targetRequirement, Context listenerContext) {
        if (targetRequirement != PlaceEggRequirement.class) {
            return;
        }
        BigNumber quantity = listenerContext.getData(PlaceEggRequirement.QUANTITY);
        if (quantity == null) {
            return;
        }

        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof PlaceEggRequirement placeRequirement)) continue;

                guideState.addProgress(placeRequirement.getId(), quantity);
            }
        });
    }

}
