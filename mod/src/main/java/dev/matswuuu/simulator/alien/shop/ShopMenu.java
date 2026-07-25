package dev.matswuuu.simulator.alien.shop;

import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.resource.ResourceElement;
import dev.matswuuu.simulator.game.resource.GameResource;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class ShopMenu extends AbstractMenu {

    private Shop shop;

    private Switcher categorySwitcher;
    private VerticalScrollView<GridLayout> productScroll;
    private HorizontalLayout balanceLayout;

    private final VerticalLayout leftBlock;
    private final VerticalLayout rightBlockWrapper;
    private ShopInfoElement rightBlock;

    private Collection<GameResource> playerResources = Collections.emptyList();
    private ShopProductElement selectedElement;

    public ShopMenu() {
        this.rightBlockWrapper = new VerticalLayout()
                .setInset(14)
                .setColor(BACKGROUND_COLOR);

        this.leftBlock = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(BACKGROUND_COLOR);

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlockWrapper);

        getRootElement()
                .addChild(layout);
    }

    public void setShop(Shop shop) {
        this.shop = shop;

        leftBlock.clearChildren();
        rightBlockWrapper.clearChildren();

        rebuildRightBlock();
        rebuildLeftBlock();

        setHeader(shop.getDisplayName());

        if (balanceLayout == null) {
            this.balanceLayout = new HorizontalLayout()
                    .setSpacing(8)
                    .setPos(new V3(-14, 0))
                    .setOriginAndAlign(Relative.RIGHT);
            header.getBackgroundCarved()
                    .addChild(balanceLayout);
        }
    }

    private void rebuildLeftBlock() {
        List<String> categories = shop.getCategories().stream()
                .map(ShopCategory::getDisplayName)
                .collect(Collectors.toList());
        categorySwitcher = new Switcher(categories)
                .setSize(new V3(826, 38))
                .setEnabled(categories.size() > 1);
        double sizeX = categorySwitcher.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));

        productScroll = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(826 - 14, 526 + (categorySwitcher.isEnabled() ? 0 : 38 + 14)));
        productScroll.getHandle()
                .setColor(Palette.GREY_62);
        productScroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        productScroll.getLayout()
                .setColumns(4)
                .setSpacing(8);

        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            productScroll.clearChildren();
            ShopCategory category = shop.getCategories().get(event.getIndex());
            for (ShopProduct product : category.getProducts()) {
                productScroll.addChild(createProductElement(product));
            }
            setSelectedElement((ShopProductElement) productScroll.getChild(0));
        });
        categorySwitcher.setSelected(0, true);

        leftBlock
                .addChild(categorySwitcher, new Wrapper(productScroll));
    }

    private void rebuildRightBlock() {
        this.rightBlock = rightBlock();
        rightBlockWrapper.addChild(rightBlock);
    }

    private ShopInfoElement rightBlock() {
        return new EggInfoElement(shop);
    }

    private ShopProductElement createProductElement(ShopProduct product) {
        ShopProductElement element = new ShopProductElement(product);
        element.registerEvent(ButtonLeftActionEvent.class, event -> setSelectedElement(element));
        return element;
    }

    private void setSelectedElement(ShopProductElement element) {
        if (selectedElement != null) {
            selectedElement.setActiveInstant(true);
        }
        selectedElement = element;
        selectedElement.setActiveInstant(false);

        ShopProduct product = element.getProduct();
        rightBlock.select(product);
        rightBlock.updateState(playerResources, product);
    }

    public void updateBalance(Collection<GameResource> balance) {
        this.playerResources = balance;
        balanceLayout.clearChildren();
        for (GameResource resource : balance) {
            balanceLayout.addChild(new ResourceElement(resource, false));
        }
        setSelectedElement(selectedElement);
    }

}
