package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerClaimAlienPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerClaimAllPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerFillEggsPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.tutorial.TutorialHintElement;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.Toggle;
import gg.cristalix.enginex.event.element.ToggleUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.tooltip.custom.data.TooltipData;
import lombok.Getter;
import lombok.Setter;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class AutoGrowerMenu extends AbstractAutoIncubatorMenu {

    private static final String TUTORIAL_ID = "alien.auto_grower";

    private final DonateModal donateModal = new DonateModal();
    private final Text incubatorSlotsText;
    private final Text growingEggsText;
    private final Text aliensText;
    private Toggle enableToggle;
    private Toggle autoMergeToggle;

    @Setter
    private boolean available;
    @Setter
    private boolean autoMergeAvailable;
    @Setter
    @Getter
    private String worldId;

    public AutoGrowerMenu() {
        VerticalLayout inventoryLayout = inventoryLayout();
        VerticalLayout eggLayout = eggLayout();
        VerticalLayout alienLayout = alienLayout();

        TutorialHintElement inventoryHint = new TutorialHintElement(inventoryLayout)
                .setText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_INVENTORY_HINT))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        TutorialHintElement inputEggsHint = new TutorialHintElement(eggLayout)
                .setText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_LOADED_HINT))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        TutorialHintElement outputAliensHint = new TutorialHintElement(alienLayout)
                .setText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_READY_HINT))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);

        HorizontalLayout layout = itemsLayout(inputEggsHint, outputAliensHint, inventoryLayout.getSizeX());

        this.incubatorSlotsText = statisticsValueText();
        this.growingEggsText = statisticsValueText();
        this.aliensText = statisticsValueText();

        double statisticsX = (layout.getSizeX() - 8 - 8) / 3;
        CarvedRectangle slotStatistics = statisticsCarved(statisticsX, SimulatorI18n.of(AlienI18n.AUTO_GROWER_SLOTS_STAT), incubatorSlotsText);
        CarvedRectangle eggStatistics = statisticsCarved(statisticsX, SimulatorI18n.of(AlienI18n.AUTO_GROWER_GROWING_STAT), growingEggsText)
                .setTooltip(
                        TooltipData.builder()
                                .linesArray(SimulatorI18n.of(AlienI18n.AUTO_GROWER_GROWING_TOOLTIP))
                                .autoSkip(300)
                                .build()
                );
        CarvedRectangle alienStatistics = statisticsCarved(statisticsX, SimulatorI18n.of(AlienI18n.AUTO_GROWER_READY_STAT), aliensText);
        HorizontalLayout statisticsBlock = new HorizontalLayout()
                .setSpacing(8)
                .addChild(slotStatistics, eggStatistics, alienStatistics);

        CarvedRectangle infoCarved = infoCarved()
                .setSize(new V3(layout.getSizeX(), 14 + 38 + 10 + 38 + 14));

        TutorialHintElement statisticsHint = new TutorialHintElement(statisticsBlock)
                .setText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_STATS_HINT))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        TutorialHintElement controlsHint = new TutorialHintElement(infoCarved)
                .setText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_CONTROLS_HINT))
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        getRootElement()
                .addChild(statisticsHint, layout, controlsHint, inventoryHint);
        setHeader(SimulatorI18n.of(AlienI18n.AUTO_GROWER_HEADER));

        getTutorialSequence().addHint(
                statisticsHint,
                inventoryHint,
                inputEggsHint,
                outputAliensHint,
                controlsHint
        );

        setGrowerEnabled(true);
        addModals(donateModal);
        init();
    }

    private CarvedRectangle infoCarved() {
        Text enableText = new Text(SimulatorI18n.of(AlienI18n.AUTO_GROWER_ENABLE));
        this.enableToggle = new Toggle();
        enableToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            if (!checkAvailable()) {
                Animation.stop(enableToggle);
                enableToggle.setStatusInstant(!enableToggle.getBooleanStatus(), false);
                enableToggle.setStatusInstant(!enableToggle.getBooleanStatus(), false);
                enableToggle.setInteractive(true);
                return;
            }

            sendUpdateAutoGrower(Collections.emptyList(), Collections.emptyList());
        });
        HorizontalLayout enableLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(enableText, enableToggle);

        Text autoMergeText = new Text(SimulatorI18n.of(AlienI18n.AUTO_GROWER_AUTO_MERGE));
        this.autoMergeToggle = new Toggle();
        autoMergeToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            if (!openAutoMergeModalIfNotAvailable()) {
                Animation.stop(autoMergeToggle);
                autoMergeToggle.setInteractive(true);
                autoMergeToggle.setStatusInstant(!autoMergeToggle.getBooleanStatus(), false);
                return;
            }

            sendUpdateAutoGrower(Collections.emptyList(), Collections.emptyList());
        });
        HorizontalLayout mergeLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(autoMergeText, autoMergeToggle);

        VerticalLayout toggleLayout = new VerticalLayout()
                .setSpacing(14)
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(enableLayout, mergeLayout);

        VerticalLayout buttonLayout = new VerticalLayout()
                .setSpacing(10)
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(fillEggButton(), claimAllButton());

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(toggleLayout, buttonLayout);
    }

    @Override
    protected boolean checkAvailable() {
        if (available) return true;

        donateModal.load("auto-grower");
        donateModal.setOnSuccessPurchase(() -> available = true);
        donateModal.open();
        return false;
    }

    private boolean openAutoMergeModalIfNotAvailable() {
        if (autoMergeAvailable) return true;

        donateModal.load("auto-merge");
        donateModal.setOnSuccessPurchase(() -> autoMergeAvailable = true);
        donateModal.open();
        return false;
    }

    @Override
    protected CompletableFuture<ItemsResponse> requestItems(Map<String, Integer> offsets) {
        String requestWorldId = worldId;
        OpenAutoGrowerMenuPayload payload = new OpenAutoGrowerMenuPayload();
        payload.setWorldId(worldId);
        payload.setOffset(offsets);

        return MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_AUTO_GROWER_MENU,
                payload,
                AlienChannel.RESPONSE_AUTO_GROWER_MENU,
                OpenAutoGrowerMenuPayload.class
        ).thenApply(response -> {
            if (response == null || !Objects.equals(requestWorldId, response.getWorldId())
                    || !Objects.equals(worldId, response.getWorldId())) {
                return null;
            }
            return new ItemsResponse(response.getTotalCount(), response.getItems());
        });
    }

    @Override
    protected void sendAddInputEgg(UUID eggId) {
        sendUpdateAutoGrower(Collections.singletonList(eggId), Collections.emptyList());
    }

    @Override
    protected void sendRemoveInputEgg(UUID eggId) {
        sendUpdateAutoGrower(Collections.emptyList(), Collections.singletonList(eggId));
    }

    @Override
    protected void sendClaimAlien(UUID alienId) {
        MessageService.get().sendJson(
                AlienChannel.CLAIM_GROWER_ALIEN,
                new AutoGrowerClaimAlienPayload(worldId, alienId)
        );
    }

    @Override
    protected void sendFillEggs() {
        MessageService.get().sendJson(
                AlienChannel.FILL_AUTO_GROWER_EGGS,
                new AutoGrowerFillEggsPayload(worldId)
        );
    }

    @Override
    protected void sendClaimAllAliens() {
        MessageService.get().sendJson(
                AlienChannel.CLAIM_ALL_GROWER_ALIENS,
                new AutoGrowerClaimAllPayload(worldId)
        );
    }

    @Override
    public String getTutorialId() {
        return TUTORIAL_ID;
    }

    public void setGrowerEnabled(boolean growerEnabled) {
        enableToggle.setStatusInstant(growerEnabled, false);
    }

    public void setAutoMerge(boolean autoMerge) {
        autoMergeToggle.setStatusInstant(autoMerge, false);
    }

    public void updateStatics(int incubatorSlots,
                              int growingEggs,
                              int aliensDone) {
        incubatorSlotsText.setValue(String.valueOf(incubatorSlots));
        growingEggsText.setValue(String.valueOf(growingEggs));
        aliensText.setValue(String.valueOf(aliensDone));
    }

    private void sendUpdateAutoGrower(List<UUID> addInputEggs,
                                      List<UUID> removeInputEggs) {
        MessageService.get().sendJson(
                AlienChannel.UPDATE_AUTO_GROWER,
                new UpdateAutoGrowerPayload(
                        worldId,
                        addInputEggs,
                        removeInputEggs,
                        enableToggle.getBooleanStatus(),
                        autoMergeToggle.getBooleanStatus()
                )
        );
    }

}
