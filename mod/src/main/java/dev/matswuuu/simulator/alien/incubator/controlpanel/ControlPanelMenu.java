package dev.matswuuu.simulator.alien.incubator.controlpanel;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.InteractIncubatorSlotPayload;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.tabs.Tabs;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.TabsUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ControlPanelMenu extends AbstractMenu {

    private static final double INSET = 14;
    private static final double BLOCK_SPACING = 14;
    private static final double LEFT_BLOCK_WIDTH = 412;
    private static final double CONTROL_PADDING_Y = 18;
    private static final double TEXT_SPACING = 10;

    private static final V3 SLOT_SIZE = new V3(192, 192);
    private static final V3 SLOT_DISPLAY_SIZE = new V3(128, 128);
    private static final int COLUMNS = 7;
    private static final int ROWS = 4;
    private static final int SLOT_SPACING = 10;

    private static final ButtonColor WORLD_BUTTON_COLOR = ButtonColor.GRAY_62
            .withHoverColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withNonActiveColor(ButtonColor.GRAY_62.getDefaultColor())
            .withActiveOutlineColor(Palette.BLUE)
            .withHoverOutlineColor(Palette.BLUE_LIGHT)
            .withNonActiveOutlineColor(Palette.BLUE);

    // Left block
    private VerticalScrollView<VerticalLayout> worldScroll;
    private Button selectedWorldButton;

    // Right block
    private Text worldStatsText;
    private Text headerStatsText;
    private LazyVerticalScroll slotScroll;

    private ControlPanelMenuPayload.WorldData selectedWorld;

    private final List<ControlPanelMenuPayload.SlotData> slots = new ArrayList<>();
    private int totalCount = -1;
    private int requestGeneration;
    private int selectedTabIndex = 0;

    public ControlPanelMenu() {
        AbstractElement<?> rightBlock = rightBlock();
        AbstractElement<?> leftBlock = leftBlock(rightBlock.getSizeY());

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(BLOCK_SPACING)
                .addChild(leftBlock, rightBlock);
        getRootElement()
                .addChild(layout);

        setHeader(SimulatorI18n.of(AlienI18n.CONTROL_PANEL_HEADER));
    }

    private AbstractElement<?> leftBlock(double height) {
        double contentWidth = LEFT_BLOCK_WIDTH - INSET * 2;

        this.worldScroll = new VerticalScrollView<>(VerticalLayout.class);
        worldScroll.getHandle()
                .setColor(Palette.GREY_62);
        worldScroll.getBar()
                .setColor(Palette.GREY_DARK_62);

        Wrapper wrapper = new Wrapper(worldScroll);
        BlockElement<Wrapper> block = AbstractMenu.getBlock(SimulatorI18n.of(AlienI18n.LOCATIONS_BLOCK), contentWidth, wrapper);
        block.setInset(INSET)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        double barWidth = worldScroll.getBar().getPosX() + worldScroll.getBar().getSizeX();
        double scrollHeight = height - INSET * 2 - block.getTitleElement().getSizeY() - block.getSpacing();
        worldScroll.setSize(new V3(contentWidth - barWidth, scrollHeight));
        wrapper.setSize(new V3(contentWidth, scrollHeight));

        return block;
    }

    private AbstractElement<?> rightBlock() {
        this.slotScroll = new LazyVerticalScroll();
        slotScroll.setEmptyText(SimulatorI18n.of(AlienI18n.SLOTS_EMPTY))
                .setElementSize(SLOT_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(SLOT_SPACING);
        slotScroll.setHasMoreData(this::hasMoreData);
        slotScroll.setTotalCount(() -> totalCount);
        slotScroll.setLoadedCount(slots::size);
        slotScroll.setLoadMore(this::load);

        double blockWidth = slotScroll.getSizeX() + INSET * 2;

        Tabs slotTabs = new Tabs(SimulatorI18n.of(AlienI18n.INCUBATOR_TAB), SimulatorI18n.of(AlienI18n.LABORATORY_TAB))
                .setPos(new V3(INSET, CONTROL_PADDING_Y));
        slotTabs.registerEvent(TabsUpdateEvent.class, event -> {
            this.selectedTabIndex = event.getIndex();
            if (slotScroll.isLoading()) {
                return;
            }

            if (selectedWorld == null) {
                slotScroll.finishLoading();
                renderSlots();
                slotScroll.updateLazyState(false, true);
                return;
            }

            renderSlots();

            if (hasMoreData()) {
                slotScroll.manualLoading();
            }
        });

        this.worldStatsText = new Text()
                .setTooltip(SimulatorI18n.of(AlienI18n.SLOTS_USED_TOOLTIP));
        this.headerStatsText = new Text();
        HorizontalLayout textLayout = new HorizontalLayout()
                .setSpacing(TEXT_SPACING)
                .setPos(new V3(-INSET, slotTabs.getPosY()))
                .setOriginAndAlign(Relative.TOP_RIGHT)
                .addChild(worldStatsText, headerStatsText);

        CarvedRectangle controlCarved = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setCarveOutlines(false, false, true, false)
                .setColor(Palette.WHITE_0)
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(new V3(blockWidth, slotTabs.getSizeY() + CONTROL_PADDING_Y * 2))
                .addChild(slotTabs, textLayout);

        slotScroll.setPos(new V3(INSET, controlCarved.getPosY() + controlCarved.getScaledSizeY() + INSET));

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(blockWidth, slotScroll.getPosY() + slotScroll.getSizeY() + INSET))
                .addChild(controlCarved, slotScroll);
    }

    private boolean hasMoreData() {
        return totalCount == -1 || totalCount > slots.size();
    }

    public void setWorlds(List<ControlPanelMenuPayload.WorldData> worlds) {
        this.selectedWorldButton = null;

        worldScroll.clearChildren();
        for (ControlPanelMenuPayload.WorldData world : worlds) {
            Text worldNameText = new Text(world.getDisplayName())
                    .setFont(Font.MINECRAFT_FIVE)
                    .setPos(new V3(INSET, INSET));
            Text slotText = new Text(world.getOccupiedSlots() + "/" + world.getTotalSlots())
                    .setColor(MinecraftColor.MINECRAFT_7)
                    .setPos(new V3(INSET, worldNameText.getPosY() + worldNameText.getSizeY() + TEXT_SPACING));

            Text statsText = new Text(formatProduction(world.getProductionPerSecond(), world.getProductionTrend()))
                    .setPos(new V3(-INSET, worldNameText.getPosY()))
                    .setOriginAndAlign(Relative.TOP_RIGHT);

            Button button = new Button()
                    .setButtonColor(WORLD_BUTTON_COLOR)
                    .setSize(new V3(worldScroll.getSizeX(), slotText.getPosY() + slotText.getSizeY() + INSET))
                    .addChild(worldNameText, slotText, statsText);
            button.setActiveInstant(world.isAvailable());
            button.registerEvent(ButtonLeftActionEvent.class, event -> selectWorld(button, world));

            worldScroll.addChild(button);
        }

        selectWorld((Button) worldScroll.getChild(0), worlds.get(0));
    }

    public void selectWorld(Button button, ControlPanelMenuPayload.WorldData world) {
        if (selectedWorldButton != null) {
            selectedWorldButton.setActiveInstant(true);
        }
        selectedWorld = world;
        selectedWorldButton = button;
        selectedWorldButton.setActiveInstant(false);
        resetSlots();
        slotScroll.manualLoading();
        worldStatsText.setValue(selectedWorld.getOccupiedSlots() + "/" + selectedWorld.getTotalSlots());
        headerStatsText.setValue(formatProduction(selectedWorld.getProductionPerSecond(), world.getProductionTrend()));
    }

    private static String formatProduction(String productionPerSecond, int trend) {
        return productionPerSecond != null ? SimulatorI18n.of(AlienI18n.PRODUCTION_PER_MINUTE, trendPrefix(trend) + productionPerSecond) : "";
    }

    private void load(int offset) {
        if (selectedWorld == null) {
            slotScroll.finishLoading();
            updateState();
            return;
        }
        slotScroll.prepareLoading();

        ControlPanelMenuPayload.WorldData world = selectedWorld;
        int generation = requestGeneration;
        MessageService.get().sendAndAwait(
                ControlPanelMenuPayload.REQUEST_CONTROL_PANEL_MENU,
                new ControlPanelMenuPayload(world.getId(), offset),
                ControlPanelMenuPayload.RESPONSE_CONTROL_PANEL_MENU,
                ControlPanelMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration || !world.equals(selectedWorld)) {
                return;
            }

            if (throwable != null) {
                renderSlots();
                LoggerUtils.error("Unexpected error while loading control panel slots", throwable);
                return;
            }

            int newTotalCount = response.getTotalCount();
            if (offset > 0 && newTotalCount != totalCount) {
                resetSlots();
                slotScroll.manualLoading();
                return;
            }

            totalCount = newTotalCount;
            if (response.getSlots() != null) {
                slots.addAll(response.getSlots());
            }

            renderSlots();
        });
    }

    private AbstractElement<?> createElement(ControlPanelMenuPayload.SlotData slot) {
        Text indexText = new Text("#" + (slot.getIndex() + 1))
                .setColor(slot.isFree() ? MinecraftColor.MINECRAFT_7 : MinecraftColor.MINECRAFT_6)
                .setPos(new V3(INSET, INSET))
                .setOriginAndAlign(Relative.TOP_LEFT);
        indexText.setAutoSkip(SLOT_SIZE.getX() - indexText.getPosX() * 2);
        Text statsText = new Text(formatProduction(slot.getProductionPerSecond(), slot.getProductionTrend()))
                .setPos(new V3(-INSET, indexText.getPosY()))
                .setOriginAndAlign(Relative.TOP_RIGHT);

        Button button = new Button()
                .setButtonColorInstant(ButtonColor.GRAY_62)
                .setSize(SLOT_SIZE);

        // Centered in the area below the index/stats row
        double headerBottom = indexText.getPosY() + indexText.getSizeY();
        CompoundDisplay displayElement = new CompoundDisplay()
                .setSize(SLOT_DISPLAY_SIZE)
                .setPos(new V3(0, headerBottom / 2))
                .setOriginAndAlign(Relative.CENTER);
        GameObject occupant = slot.getOccupant();
        if (occupant != null) {
            displayElement.apply(occupant);
            Tooltip.add(button, () -> Tooltip.update(occupant));
        } else if (slot.isAvailable()) {
            TextDisplay textDisplay = new TextDisplay();
            textDisplay.setText(SimulatorI18n.of(AlienI18n.SLOT_EMPTY_TEXT));
            displayElement.apply(textDisplay);
            button.setTooltip(SimulatorI18n.of(AlienI18n.SLOT_FREE_TOOLTIP));
        } else {
            TextureDisplay textureDisplay = new TextureDisplay();
            textureDisplay.setPath(SimulatorTexture.LOCK.toString());
            displayElement.apply(textureDisplay);
            button.setTooltip(SimulatorI18n.of(AlienI18n.SLOT_UNAVAILABLE_TOOLTIP));
        }

        button.addChild(indexText, statsText, displayElement);
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            MessageService.get().sendJson(
                    AlienChannel.INTERACT_INCUBATOR_SLOT,
                    new InteractIncubatorSlotPayload(slot.getSlotId()));
        });

        return button;
    }

    private void renderSlots() {
        boolean factoryTab = selectedTabIndex == 1;
        slotScroll.renderLoadedChildren(slots.stream()
                .filter(slot -> slot.isFactorySlot() == factoryTab)
                .sorted(Comparator.comparing(ControlPanelMenuPayload.SlotData::isAvailable)
                        .thenComparing(ControlPanelMenuPayload.SlotData::isFree).reversed())
                .map(this::createElement)
                .collect(Collectors.toList()));
        worldStatsText.setValue(selectedWorld.getOccupiedSlots() + "/" + selectedWorld.getTotalSlots());
        headerStatsText.setValue(formatProduction(selectedWorld.getProductionPerSecond(), selectedWorld.getProductionTrend()));
        updateState();
    }

    private static String trendPrefix(int trend) {
        if (trend > 0) {
            return "\uE0BB §a";
        }
        if (trend < 0) {
            return "\uE0BA §c";
        }
        return "";
    }

    private void updateState() {
        boolean hasMoreData = hasMoreData();
        boolean factoryTab = selectedTabIndex == 1;
        boolean filteredEmpty = true;
        for (ControlPanelMenuPayload.SlotData slot : slots) {
            if (slot.isFactorySlot() == factoryTab) {
                filteredEmpty = false;
                break;
            }
        }
        boolean empty = filteredEmpty && totalCount != -1 && !hasMoreData;
        slotScroll.updateLazyState(hasMoreData, empty);
    }

    private void resetSlots() {
        slots.clear();
        totalCount = -1;
        requestGeneration++;
        slotScroll.reset();
    }

    @Override
    public void open() {
        super.open();
        resetSlots();
        if (selectedWorld != null) {
            slotScroll.manualLoading();
        } else {
            slotScroll.updateLazyState(false, true);
        }
    }

}
