package dev.matswuuu.simulator.alien.incubator.controlpanel;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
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
import java.util.List;
import java.util.stream.Collectors;

public class ControlPanelMenu extends AbstractMenu {

    private static final double X = 1872;
    private static final double LEFT_X = 412;
    private static final double BOTTOM_Y = 884;

    private static final V3 SLOT_SIZE = new V3(192, 192);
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

    // Top block
    private HorizontalLayout statsLayout;

    // Left block
    private VerticalScrollView<VerticalLayout> worldScroll;
    private Button selectedWorldButton;

    // Right block
    private Text worldStatsText;
    private LazyVerticalScroll slotScroll;

    private String selectedWorldId;

    private final List<ControlPanelMenuPayload.SlotData> slots = new ArrayList<>();
    private int totalCount = -1;
    private int requestGeneration;
    private int selectedTabIndex = 0;

    public ControlPanelMenu() {
        AbstractElement<?> topBlock = topBlock();
        AbstractElement<?> leftBlock = leftBlock();
        AbstractElement<?> rightBlock = rightBlock();

        HorizontalLayout bottomLayout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);
        VerticalLayout layout = new VerticalLayout()
                .setSpacing(14)
                .addChild(topBlock, bottomLayout);
        getRootElement()
                .addChild(layout);

        setHeader("Панель управления");
    }

    private AbstractElement<?> topBlock() {
        this.statsLayout = new HorizontalLayout()
                .setSpacing(10);

        return new VerticalLayout()
                .addChild(statsLayout);
    }

    private AbstractElement<?> leftBlock() {
        double inset = 14;

        this.worldScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(LEFT_X - inset * 2 - 14, BOTTOM_Y - inset * 2));
        worldScroll.getHandle()
                .setColor(Palette.GREY_62);
        worldScroll.getBar()
                .setColor(Palette.GREY_DARK_62);

        return AbstractMenu.getBlock("Локации", LEFT_X - inset * 2, new Wrapper(worldScroll))
                .setInset(inset)
                .setColor(AbstractMenu.BACKGROUND_COLOR);
    }

    private AbstractElement<?> rightBlock() {
        double blockX = X - LEFT_X - 14;

        Tabs slotTabs = new Tabs("Инкубатор", "Лаборатория")
                .setPos(new V3(10, 10));
        slotTabs.registerEvent(TabsUpdateEvent.class, event -> {
            selectedTabIndex = event.getIndex();
            renderSlots();
        });

        this.worldStatsText = new Text("")
                .setPos(new V3(-14, 14))
                .setOriginAndAlign(Relative.TOP_RIGHT);

        CarvedRectangle controlCarved = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setCarveOutlines(false, false, true, false)
                .setColor(Palette.WHITE_0)
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(new V3(blockX, 10 + 38 + 10))
                .addChild(slotTabs, worldStatsText);

        this.slotScroll = new LazyVerticalScroll();
        slotScroll.setEmptyText("Здесь будут слоты")
                .setElementSize(SLOT_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(SLOT_SPACING)
                .setPos(new V3(14, controlCarved.getPosY() + controlCarved.getScaledSizeY() + 14));
        slotScroll.setHasMoreData(this::hasMoreData);
        slotScroll.setTotalCount(() -> totalCount);
        slotScroll.setLoadedCount(slots::size);
        slotScroll.setLoadMore(this::load);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(blockX, BOTTOM_Y))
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
                    .setPos(new V3(14, 14));
            Text slotText = new Text()
                    .setColor(MinecraftColor.MINECRAFT_7)
                    .setPos(new V3(14, worldNameText.getPosY() + worldNameText.getSizeY() + 10));

            Text statsText = new Text()
                    .setPos(new V3(-14, 14))
                    .setOriginAndAlign(Relative.TOP_RIGHT);

            Button button = new Button()
                    .setSize(new V3(worldScroll.getSizeX(), 14 + 16 + 10 + 16 + 14))
                    .setButtonColor(WORLD_BUTTON_COLOR)
                    .addChild(worldNameText, slotText, statsText);
            button.registerEvent(ButtonLeftActionEvent.class, event -> selectWorld(button, world.getId()));

            worldScroll.addChild(button);
        }

        selectWorld((Button) worldScroll.getChild(0), worlds.get(0).getId());
    }

    public void selectWorld(Button button, String worldId) {
        if (selectedWorldButton != null) {
            selectedWorldButton.setActiveInstant(true);
        }
        selectedWorldId = worldId;
        selectedWorldButton = button;
        selectedWorldButton.setActiveInstant(false);
        resetSlots();
        slotScroll.manualLoading();

        int occupied = 0;
        int total = 0;
        worldStatsText.setValue();
    }

    private void load(int offset) {
        if (selectedWorldId == null) {
            slotScroll.finishLoading();
            updateState();
            return;
        }
        slotScroll.prepareLoading();

        String worldId = selectedWorldId;
        int generation = requestGeneration;
        MessageService.get().sendAndAwait(
                ControlPanelMenuPayload.REQUEST_CONTROL_PANEL_MENU,
                new ControlPanelMenuPayload(worldId, offset),
                ControlPanelMenuPayload.RESPONSE_CONTROL_PANEL_MENU,
                ControlPanelMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration || !worldId.equals(selectedWorldId)) {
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
        Text indexText = new Text("#" + slot.getIndex() + 1)
                .setAutoSkip(SLOT_SIZE.getX() - 20)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(10, 8))
                .setOriginAndAlign(Relative.TOP_LEFT);

        Button button = new Button()
                .setButtonColorInstant(ButtonColor.GRAY_62)
                .setSize(SLOT_SIZE)
                .addChild(indexText);

        GameObject occupant = slot.getOccupant();
        if (occupant instanceof HasRarity) {
            HasRarityElement element = new HasRarityElement();
            element.setItem((HasRarity) occupant)
                    .setOriginAndAlign(Relative.CENTER);
            button.addChild(element);
        } else {
            Text emptyText = new Text(slot.isAvailable() ? "Пусто" : "Закрыто")
                    .setOriginAndAlign(Relative.CENTER);
            button.addChild(emptyText);
        }

        return button;
    }

    private void renderSlots() {
        boolean factoryTab = selectedTabIndex == 1;
        slotScroll.renderLoadedChildren(slots.stream()
                .filter(slot -> slot.isFactorySlot() != factoryTab)
                .map(this::createElement)
                .collect(Collectors.toList()));
        updateState();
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
        if (selectedWorldId != null) {
            slotScroll.manualLoading();
        } else {
            slotScroll.updateLazyState(false, true);
        }
    }

}
