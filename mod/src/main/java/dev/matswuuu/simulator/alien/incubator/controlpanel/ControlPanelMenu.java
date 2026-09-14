package dev.matswuuu.simulator.alien.incubator.controlpanel;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

public class ControlPanelMenu extends AbstractMenu {

    private static final double X = 1872;
    private static final double LEFT_X = 450;
    private static final double BOTTOM_Y = 600;

    private static final V3 SLOT_SIZE = new V3(192, 192);
    private static final int COLUMNS = 6;
    private static final int ROWS = 6;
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
    private LazyVerticalScroll slotScroll;

    private List<ControlPanelMenuPayload.WorldData> worlds = new ArrayList<>();
    private String selectedWorldId;

    private final List<ControlPanelMenuPayload.SlotData> slots = new ArrayList<>();
    private int totalCount = -1;
    private int requestGeneration;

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
        CarvedRectangle controlCarved = new CarvedRectangle()
                .setCarveCorners(true, true, false, false)
                .setCarveOutlines(false, false, true, false)
                .setColor(Palette.WHITE_0)
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(new V3(blockX, 10 + 38 + 10));

        this.slotScroll = new LazyVerticalScroll();
        slotScroll.setEmptyText("Здесь будут слоты")
                .setElementSize(SLOT_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(SLOT_SPACING)
                .setPos(new V3(14, 14));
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
        this.worlds = new ArrayList<>(worlds);
        if (selectedWorldId == null && !this.worlds.isEmpty()) {
            selectedWorldId = this.worlds.get(0).getId();
        }
        renderWorlds();
    }

    public void selectWorld(Button button, String worldId) {
        if (worldId.equals(selectedWorldId)) {
            return;
        }

        if (selectedWorldButton != null) {
            selectedWorldButton.setActiveInstant(true);
        }
        selectedWorldId = worldId;
        selectedWorldButton = button;
        selectedWorldButton.setActiveInstant(false);
        resetSlots();
        slotScroll.manualLoading();
    }

    private void renderWorlds() {
        worldScroll.clearChildren();
        selectedWorldButton = null;
        for (ControlPanelMenuPayload.WorldData world : worlds) {
            Button button = new Button(world.getDisplayName())
                    .setSize(new V3(worldScroll.getSizeX(), 38))
                    .setButtonColor(WORLD_BUTTON_COLOR);
            button.registerEvent(ButtonLeftActionEvent.class, event -> selectWorld(button, world.getId()));

            if (world.getId().equals(selectedWorldId)) {
                button.setActiveInstant(false);
                selectedWorldButton = button;
            }
            worldScroll.addChild(button);
        }
    }

    private void load(int offset) {
        if (selectedWorldId == null) {
            slotScroll.finishLoading();
            updateState();
            return;
        }
        slotScroll.prepareLoading();

        final String worldId = selectedWorldId;
        final int generation = requestGeneration;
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
        CarvedRectangle card = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(SLOT_SIZE);

        Text nameText = new Text(slot.getDisplayName())
                .setAutoSkip(SLOT_SIZE.getX() - 20)
                .setPos(new V3(10, 8))
                .setOriginAndAlign(Relative.TOP_LEFT);
        card.addChild(nameText);

        GameObject occupant = slot.getOccupant();
        if (occupant instanceof HasRarity) {
            HasRarityElement element = new HasRarityElement();
            element.setItem((HasRarity) occupant)
                    .setPos(new V3(SLOT_SIZE.getX() / 2, SLOT_SIZE.getY() / 2 + 10))
                    .setOriginAndAlign(Relative.CENTER);
            card.addChild(element);
        } else {
            Text emptyText = new Text(slot.isAvailable() ? "Пусто" : "Закрыто")
                    .setPos(new V3(SLOT_SIZE.getX() / 2, SLOT_SIZE.getY() / 2 + 10))
                    .setOriginAndAlign(Relative.CENTER);
            card.addChild(emptyText);
        }
        return card;
    }

    private void renderSlots() {
        List<AbstractElement<?>> elements = new ArrayList<>();
        for (ControlPanelMenuPayload.SlotData slot : slots) {
            elements.add(createElement(slot));
        }
        slotScroll.renderLoadedChildren(elements);
        updateState();
    }

    private void updateState() {
        boolean hasMoreData = hasMoreData();
        boolean empty = slots.isEmpty() && totalCount != -1 && !hasMoreData;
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
