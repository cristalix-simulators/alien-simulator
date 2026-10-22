package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorClaimAlienPayload;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorClaimAllPayload;
import dev.matswuuu.simulator.alien.incubator.autoincubator.AutoIncubatorFillEggsPayload;
import dev.matswuuu.simulator.alien.incubator.autoincubator.OpenAutoIncubatorMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autoincubator.UpdateAutoIncubatorPayload;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementData;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Menu of a single auto incubator slot: loads eggs into the slot queue and claims the aliens it grew.
 */
public class AutoIncubatorSlotMenu extends AbstractAutoIncubatorMenu {

    private final Text growingEggText;
    private final Text eggsText;
    private final Text aliensText;

    @Getter
    private int slotId;
    private boolean available;
    private List<RequirementData> requirements = Collections.emptyList();
    private int eggsLimit;
    private int aliensLimit;
    private AlienEgg growingEgg;

    public AutoIncubatorSlotMenu() {
        VerticalLayout inventoryLayout = inventoryLayout();
        VerticalLayout eggLayout = eggLayout();
        VerticalLayout alienLayout = alienLayout();

        HorizontalLayout layout = itemsLayout(eggLayout, alienLayout, inventoryLayout.getSizeX());

        this.growingEggText = statisticsValueText();
        this.eggsText = statisticsValueText();
        this.aliensText = statisticsValueText();

        double statisticsX = (layout.getSizeX() - 8 - 8) / 3;
        HorizontalLayout statisticsBlock = new HorizontalLayout()
                .setSpacing(8)
                .addChild(
                        statisticsCarved(statisticsX, SimulatorI18n.of(AlienI18n.AUTO_INCUBATOR_GROWING_STAT), growingEggText),
                        statisticsCarved(statisticsX, SimulatorI18n.of(AlienI18n.AUTO_INCUBATOR_EGGS_STAT), eggsText),
                        statisticsCarved(statisticsX, SimulatorI18n.of(AlienI18n.AUTO_INCUBATOR_ALIENS_STAT), aliensText)
                );

        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(fillEggButton(), claimAllButton());
        CarvedRectangle controlsCarved = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(layout.getSizeX(), 14 + 38 + 14))
                .addChild(buttonLayout);

        getRootElement()
                .addChild(statisticsBlock, layout, controlsCarved, inventoryLayout);
        setHeader(SimulatorI18n.of(AlienI18n.AUTO_INCUBATOR_HEADER));

        init();
    }

    public void open(OpenAutoIncubatorMenuPayload payload) {
        this.slotId = payload.getSlotId();
        this.available = payload.isAvailable();
        this.requirements = payload.getRequirements() == null
                ? Collections.emptyList()
                : payload.getRequirements();
        this.eggsLimit = payload.getEggsLimit();
        this.aliensLimit = payload.getAliensLimit();
        this.growingEgg = null;
        setHeader(payload.getSlotDisplayName());
        updateMaximumInputEggs();
        updateStatistics();
        open();
    }

    public void update(UpdateAutoIncubatorPayload payload) {
        this.growingEgg = payload.getGrowingEgg();
        updateMaximumInputEggs();
        reset();
        manualLoadingAll();
    }

    /**
     * The eggs limit includes the growing egg, which is not listed among the input eggs.
     */
    private void updateMaximumInputEggs() {
        setMaximumInputEggs(Math.max(0, eggsLimit - (growingEgg == null ? 0 : 1)));
    }

    @Override
    protected void onItemsRendered(String category) {
        updateStatistics();
    }

    private void updateStatistics() {
        if (growingEgg == null) {
            growingEggText.setValue(SimulatorI18n.of(AlienI18n.AUTO_INCUBATOR_NOTHING_GROWING));
        } else {
            growingEggText.setValue(growingEgg.getDisplayNameColor() + growingEgg.getDisplayName()
                    + " §7" + getGrowPercent(growingEgg) + "%");
        }

        int storedEggs = getTotalItemCount(AutoIncubatorMenuCategory.INPUT_EGGS) + (growingEgg == null ? 0 : 1);
        eggsText.setValue(storedEggs + "/" + eggsLimit);
        aliensText.setValue(getTotalItemCount(AutoIncubatorMenuCategory.OUTPUT_ALIENS) + "/" + aliensLimit);
    }

    private static int getGrowPercent(AlienEgg egg) {
        if (egg.getGrowDuration() == null || egg.getGrowDuration().isZero()) {
            return 100;
        }
        long percent = egg.getGrowMillis() * 100 / egg.getGrowDuration().toMillis();
        return (int) Math.max(0, Math.min(100, percent));
    }

    @Override
    protected boolean checkAvailable() {
        if (available) return true;

        String incompleteRequirements = requirements.stream()
                .filter(requirement -> requirement.getProgress() < 1)
                .map(requirement -> requirement.getDescription().getDisplayName() + " " + requirement.getProgressText())
                .collect(Collectors.joining(", "));
        raiseError(SimulatorI18n.of(AlienI18n.AUTO_INCUBATOR_LOCKED, incompleteRequirements));
        return false;
    }

    @Override
    protected CompletableFuture<ItemsResponse> requestItems(Map<String, Integer> offsets) {
        int requestSlotId = slotId;
        OpenAutoIncubatorMenuPayload payload = new OpenAutoIncubatorMenuPayload();
        payload.setSlotId(slotId);
        payload.setOffset(offsets);

        return MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_AUTO_INCUBATOR_MENU,
                payload,
                AlienChannel.RESPONSE_AUTO_INCUBATOR_MENU,
                OpenAutoIncubatorMenuPayload.class
        ).thenApply(response -> {
            if (response == null || response.getSlotId() != requestSlotId || response.getSlotId() != slotId) {
                return null;
            }
            return new ItemsResponse(response.getTotalCount(), response.getItems());
        });
    }

    @Override
    protected void sendAddInputEgg(UUID eggId) {
        MessageService.get().sendJson(
                AlienChannel.UPDATE_AUTO_INCUBATOR,
                new UpdateAutoIncubatorPayload(slotId, Collections.singletonList(eggId), Collections.emptyList())
        );
    }

    @Override
    protected void sendRemoveInputEgg(UUID eggId) {
        MessageService.get().sendJson(
                AlienChannel.UPDATE_AUTO_INCUBATOR,
                new UpdateAutoIncubatorPayload(slotId, Collections.emptyList(), Collections.singletonList(eggId))
        );
    }

    @Override
    protected void sendClaimAlien(UUID alienId) {
        MessageService.get().sendJson(
                AlienChannel.CLAIM_AUTO_INCUBATOR_ALIEN,
                new AutoIncubatorClaimAlienPayload(slotId, alienId)
        );
    }

    @Override
    protected void sendFillEggs() {
        MessageService.get().sendJson(
                AlienChannel.FILL_AUTO_INCUBATOR_EGGS,
                new AutoIncubatorFillEggsPayload(slotId)
        );
    }

    @Override
    protected void sendClaimAllAliens() {
        MessageService.get().sendJson(
                AlienChannel.CLAIM_ALL_AUTO_INCUBATOR_ALIENS,
                new AutoIncubatorClaimAllPayload(slotId)
        );
    }

}
