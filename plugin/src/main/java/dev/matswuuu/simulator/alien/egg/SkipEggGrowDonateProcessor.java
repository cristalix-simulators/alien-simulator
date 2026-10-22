package dev.matswuuu.simulator.alien.egg;

import dev.matswuuu.simulator.alien.egg.config.AlienEggDefinition;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.SkipEggGrowingPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import ru.cristalix.core.invoice.TransactionCategory;

import java.util.Map;
import java.util.Optional;

public class SkipEggGrowDonateProcessor implements DonateProcessor<AlienSimulatorPlayer, SkipEggGrowingPayload> {

    public static final String DONATE_ID = "skip-egg-grow";

    private final EggHatchingService eggHatchingService;

    public SkipEggGrowDonateProcessor(EggHatchingService eggHatchingService) {
        this.eggHatchingService = eggHatchingService;
    }

    public static DonateProductProperties createProduct(GameObjectService gameObjectService) {
        int maxPrice = gameObjectService.getAllDefinitions(AlienEggDefinition.class).stream()
                .mapToInt(definition -> definition.getSkipGrowPrice().getMax())
                .max()
                .orElseThrow();

        DonateProductProperties product = new DonateProductProperties();
        product.setId(DONATE_ID);
        product.setPrice(Map.of(1, maxPrice));
        product.setCategory(TransactionCategory.GAME_ITEM);
        product.setHumanDescription(SimulatorI18n.of(AlienI18n.EGG_GROW_SPEEDUP_DESCRIPTION));
        product.setLimit(-1);
        return product;
    }

    public static Optional<IncubatorSlot> findGrowingSlot(AlienSimulatorPlayer simulatorPlayer,
                                                          SkipEggGrowingPayload payload) {
        return simulatorPlayer.getIncubatorSlot(payload.getSlotId())
                .filter(incubatorSlot -> incubatorSlot.getEgg() != null);
    }

    @Override
    public boolean supports(AlienSimulatorPlayer simulatorPlayer,
                            PurchaseData<SkipEggGrowingPayload> purchaseData) {
        return DONATE_ID.equals(purchaseData.id());
    }

    @Override
    public PurchaseStatus canPurchase(AlienSimulatorPlayer simulatorPlayer,
                                      PurchaseData<SkipEggGrowingPayload> purchaseData) {
        return findGrowingSlot(simulatorPlayer, purchaseData.data())
                .filter(incubatorSlot -> incubatorSlot.getEgg().getCurrentSkipGrowPrice() > 0)
                .map(_ -> PurchaseStatus.allowed())
                .orElseGet(() -> PurchaseStatus.denied(SimulatorI18n.of(AlienI18n.EGG_ALREADY_GROWN)));
    }

    @Override
    public void process(AlienSimulatorPlayer simulatorPlayer,
                        PurchaseData<SkipEggGrowingPayload> purchaseData) {
        findGrowingSlot(simulatorPlayer, purchaseData.data())
                .ifPresent(incubatorSlot -> eggHatchingService.hatchEgg(simulatorPlayer, incubatorSlot));
    }

}
