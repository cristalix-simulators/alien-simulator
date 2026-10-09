package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.SkipEggGrowDonateProcessor;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.SkipEggGrowingPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.config.DonateProductProperties;
import dev.matswuuu.simulator.donate.payload.BuyDonateProductPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import ru.cristalix.core.invoice.Invoice;

import java.util.Optional;

public class SkipEggGrowingPayloadListener implements PayloadListener<SkipEggGrowingPayload> {

    private static final String RESPONSE_CHANNEL = "sim:donate-buy-r";

    private final DonateService donateService;
    private final MessageService messageService;

    public SkipEggGrowingPayloadListener(DonateService donateService,
                                         MessageService messageService) {
        this.donateService = donateService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.SKIP_EGG_GROWING;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull SkipEggGrowingPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Optional<IncubatorSlot> incubatorSlot = SkipEggGrowDonateProcessor.findGrowingSlot(simulatorPlayer, payload);
        if (incubatorSlot.isEmpty()) {
            return;
        }

        int price = incubatorSlot.get().getEgg().getCurrentSkipGrowPrice();
        if (price <= 0) {
            return;
        }

        DonateProductProperties product = donateService.requireProduct(SkipEggGrowDonateProcessor.DONATE_ID);
        Invoice invoice = Invoice.builder()
                .price(donateService.getPrice(simulatorPlayer, price))
                .category(product.getCategory())
                .allowBonuses(product.isAllowBonuses())
                .description(product.getDescription(1))
                .humanDescription(product.getHumanDescription(1))
                .build();

        PurchaseData<SkipEggGrowingPayload> purchaseData = new PurchaseData<>(
                SkipEggGrowDonateProcessor.DONATE_ID, 1, invoice, payload);
        donateService.proceedPurchase(simulatorPlayer, purchaseData)
                .thenAccept(result -> {
                    BuyDonateProductPayload response = new BuyDonateProductPayload(SkipEggGrowDonateProcessor.DONATE_ID, 1);
                    response.setErrorMessage(result.getErrorMessage());
                    messageService.send(player, RESPONSE_CHANNEL, response);
                });
    }

}
