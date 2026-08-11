package dev.matswuuu.simulator.glossary;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.range.StatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.Mask;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

public class GlossaryPage extends Container {

    private LazyVerticalScroll previewScroll;
    private Text nameText;
    private Text rarityText;
    private CompoundDisplay display;
    private Image backgroundImage;
    private AbstractElement<?> statsTitle;
    private GridLayout statsLayout;

    private final String pageId;
    private int totalCount;
    private final List<GlossaryMenuPayload.ObjectData> objects = new ArrayList<>();
    private List<GlossaryPreviewElement> previewElements = new ArrayList<>();
    private int requestGeneration;
    private boolean initialized;
    private boolean autoSelect;
    private GlossaryPreviewElement selectedElement;

    public GlossaryPage(String pageId) {
        this.pageId = pageId;

        AbstractElement<?> leftBlock = leftBlock();
        AbstractElement<?> rightBlock = rightBlock();
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);

        setSize(new V3(1244, 522));
        addChild(layout);
    }

    public void loadInitial() {
        if (initialized) {
            return;
        }
        initialized = true;
        autoSelect = true;
        reset();
        previewScroll.manualLoading();
    }

    private AbstractElement<?> leftBlock() {
        this.previewScroll = new LazyVerticalScroll()
                .setElementSize(GlossaryPreviewElement.PREVIEW_ELEMENT_SIZE)
                .setGrid(1, 7)
                .setSpacing(8);
        previewScroll.setPos(new V3(14, 14));

        previewScroll.setHasMoreData(this::hasMoreData);
        previewScroll.setTotalCount(() -> totalCount);
        previewScroll.setLoadedCount(objects::size);
        previewScroll.setLoadMore(this::load);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(466, 552))
                .addChild(previewScroll);
    }

    private AbstractElement<?> rightBlock() {
        this.nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.24);
        this.rarityText = new Text();

        this.display = new CompoundDisplay()
                .setSize(new V3(194, 194))
                .setOriginAndAlign(Relative.CENTER);

        VerticalLayout nameLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .addChild(rarityText, nameText);
        this.backgroundImage = new Image(SimulatorTexture.BACKGROUND_1)
                .setColor(null)
                .setSize(new V3(101, 40).multiply(6))
                .setOriginAndAlign(Relative.CENTER);
        Mask displayCarved = new Mask()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(766, 250))
                .addChild(backgroundImage, nameLayout, display);

        this.statsTitle = AbstractMenu.getTitleElement("Характеристики", 766 - 28);
        this.statsLayout = new GridLayout(LayoutPriority.HORIZONTAL)
                .setSpacing(8)
                .setColumns(1);
        VerticalLayout statsBlock = AbstractMenu.getBlock(statsTitle, statsLayout)
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        VerticalScrollView<VerticalLayout> scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(766, 552))
                .addChild(displayCarved, statsBlock);
        scroll.getBar().setEnabled(false);

        return scroll;
    }

    private boolean hasMoreData() {
        return totalCount > objects.size();
    }

    private void load(int offset) {
        previewScroll.prepareLoading();
        int generation = requestGeneration;
        GlossaryMenuPayload request = new GlossaryMenuPayload();
        request.setCategory(pageId);
        request.setOffset(offset);

        MessageService.get().sendAndAwait(
                GlossaryMenuPayload.REQUEST_GLOSSARY_MENU,
                request,
                GlossaryMenuPayload.RESPONSE_GLOSSARY_MENU,
                GlossaryMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) {
                return;
            }
            if (throwable != null) {
                renderItems();
                LoggerUtils.error("Unexpected error while loading glossary items", throwable);
                return;
            }

            int newTotal = response.getTotal();
            if (offset > 0 && newTotal != totalCount) {
                reset();
                previewScroll.manualLoading();
                return;
            }

            totalCount = newTotal;
            List<ObjectData> batch = response.getObjects();
            if (batch != null) {
                objects.addAll(batch);
            }
            renderItems();

            if (autoSelect) {
                if (trySelectFirstAvailable()) {
                    autoSelect = false;
                } else if (hasMoreData() && batch != null && !batch.isEmpty()) {
                    load(objects.size());
                } else {
                    autoSelect = false;
                }
            }
        });
    }

    private void renderItems() {
        List<AbstractElement<?>> elements = new ArrayList<>(objects.size());
        previewElements = new ArrayList<>(objects.size());
        for (GlossaryMenuPayload.ObjectData objectData : objects) {
            GlossaryPreviewElement element = createElement(objectData);
            elements.add(element);
            previewElements.add(element);
        }
        previewScroll.renderLoadedChildren(elements);
        updateState();
    }

    private boolean trySelectFirstAvailable() {
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i).isAvailable()) {
                select(previewElements.get(i));
                return true;
            }
        }
        return false;
    }

    private void updateState() {
        boolean hasMore = hasMoreData();
        boolean empty = objects.isEmpty() && !hasMore;
        previewScroll.updateLazyState(hasMore, empty);
    }

    private void reset() {
        objects.clear();
        previewElements.clear();
        totalCount = 0;
        requestGeneration++;
        selectedElement = null;
        previewScroll.reset();
    }

    private GlossaryPreviewElement createElement(GlossaryMenuPayload.ObjectData objectData) {
        GlossaryPreviewElement element = new GlossaryPreviewElement(objectData);
        element.registerEvent(ButtonLeftActionEvent.class, event -> select(element));
        return element;
    }

    private CarvedRectangle createStatElement(StatRange<?> statRange) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(32, 32))
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .apply(statRange.getTextureDisplay());
        Text nameText = new Text(statRange.getDisplayName())
                .setPos(new V3(display.getPosX() + display.getSizeX() + 14, 0))
                .setOriginAndAlign(Relative.LEFT);
        Text valueText = new Text(statRange.getDisplayValue())
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(766 - 28, 48))
                .addChild(display, nameText, valueText);
    }

    private void select(GlossaryPreviewElement element) {
        if (selectedElement != null) {
            selectedElement.setActiveInstant(true);
        }
        selectedElement = element;
        element.setActiveInstant(false);

        GlossaryMenuPayload.ObjectData objectData = element.getObjectData();
        Rarity rarity = objectData.getRarity();

        nameText.setValue(objectData.getDisplayName());
        display.apply(objectData.getDisplay());
        if (rarity != null) {
            rarityText.setValue(rarity.getColoredDisplayName());
            Color rarityColor = HasRarityElement.fromRarity(rarity);
            backgroundImage.setColor(rarityColor == null ? null : rarityColor.alpha(0.62));
        } else {
            rarityText.setValue("");
        }

        StatRangeSet stats = objectData.getStats();
        IntRange statsCount = stats.getCount();
        statsTitle.getElementById("title_text", Text.class)
                .setValue(String.format("Статы (от %s до %s)", statsCount.getMin(), statsCount.getMax()));
        statsLayout.clearChildren();
        for (StatRange<?> statRange : stats.getStats()) {
            statsLayout.addChild(createStatElement(statRange));
        }
    }

}
