package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class GlossaryPage extends Container {

    private LazyVerticalScroll previewScroll;
    private Text nameText;
    private Text rarityText;

    private final String pageId;
    private int totalCount;
    private int loadedCount;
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

    private AbstractElement<?> leftBlock() {
        this.previewScroll = new LazyVerticalScroll()
                .setElementSize(GlossaryPreviewElement.PREVIEW_ELEMENT_SIZE)
                .setGrid(1, 7)
                .setSpacing(8);
        previewScroll.setPos(new V3(14, 14));

        previewScroll.setHasMoreData(this::hasMoreData);
        previewScroll.setTotalCount(() -> totalCount);
        previewScroll.setLoadedCount(() -> loadedCount);
        previewScroll.setLoadMore(this::load);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(466, 552))
                .addChild(previewScroll);
    }

    private AbstractElement<?> rightBlock() {
        this.nameText = new Text("Женек")
                .setScale(1.24);
        this.rarityText = new Text("Обычный");

        VerticalLayout nameLayout = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT)
                .addChild(rarityText, nameText);
        CarvedRectangle displayCarved = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(766, 250))
                .addChild(nameLayout);

        GridLayout statsLayout = new GridLayout(LayoutPriority.HORIZONTAL)
                .setColumns(2);
        VerticalLayout statsBlock = AbstractMenu.getBlock(AbstractMenu.getTitleElement("Характеристики", 766 - 28), statsLayout)
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR);

        VerticalScrollView<VerticalLayout> scroll = new VerticalScrollView<>(VerticalLayout.class)
                .setSize(new V3(766, 552))
                .addChild(displayCarved, statsBlock);
        scroll.getBar().setEnabled(false);

        return scroll;
    }

    private boolean hasMoreData() {
        return totalCount > loadedCount;
    }

    private void load(int offset) {

    }

    private GlossaryPreviewElement createElement(ObjectData objectData) {
        GlossaryPreviewElement element = new GlossaryPreviewElement(objectData);
        element.registerEvent(ButtonLeftActionEvent.class, event -> select(element));
        return element;
    }

    private void select(GlossaryPreviewElement element) {
        if (selectedElement != null) {
            selectedElement.setActiveInstant(true);
        }
        selectedElement = element;
        element.setActiveInstant(false);

        ObjectData objectData = element.getObjectData();
        GameObjectDefinition<?> definition = objectData.getDefinition();
        nameText.setValue(definition.getName());
        rarityText.setValue(definition instanceof HasRarityDefinition
                ? ((HasRarityDefinition) definition).getRarity().getColoredDisplayName() : "");
    }

}
