package dev.matswuuu.simulator.alien.mine.guide;

import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideStageHandler;
import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.BuyShopProductRequirement;
import dev.matswuuu.simulator.shop.ShopService;

/**
 * Completes a guide requirement to buy a pickaxe when the player already owns one, e.g. a donate pickaxe.
 *
 * <p>The pickaxe shop denies the purchase while the player has any pickaxe, so without this the requirement could
 * never be completed and the guide would be stuck on its stage.
 */
public class OwnedPickaxeGuideStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final GuideService guideService;
    private final RequirementService requirementService;
    private final ShopService shopService;

    public OwnedPickaxeGuideStageHandler(GuideService guideService,
                                         RequirementService requirementService,
                                         ShopService shopService) {
        this.guideService = guideService;
        this.requirementService = requirementService;
        this.shopService = shopService;
    }

    @Override
    public void onStageUpdated(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        if (!(simulatorPlayer instanceof AlienSimulatorPlayer alienPlayer) || alienPlayer.getPickaxe() == null) {
            return;
        }

        guideService.getCurrentRequirement(simulatorPlayer)
                .map(GuideRequirement::getRequirement)
                .filter(BuyShopProductRequirement.class::isInstance)
                .map(BuyShopProductRequirement.class::cast)
                .filter(this::isPickaxeProduct)
                .ifPresent(requirement -> complete(simulatorPlayer, stage, requirement));
    }

    private boolean isPickaxeProduct(BuyShopProductRequirement requirement) {
        return shopService.getShop(requirement.getShopName())
                .flatMap(shop -> shop.getProduct(requirement.getProductId()))
                .map(product -> product.getGameObject() instanceof OrePickaxe)
                .orElse(false);
    }

    private void complete(SimulatorPlayer simulatorPlayer, GuideStage stage, BuyShopProductRequirement requirement) {
        GuideRequirementContext context = new GuideRequirementContext(simulatorPlayer, stage);
        BigNumber missing = requirementService.getRequired(context, requirement)
                .subtract(requirementService.getCompleted(context, requirement));
        if (missing.greaterThan(BigNumber.ZERO)) {
            simulatorPlayer.getGuideState().addProgress(requirement.getId(), missing);
        }
    }

}
