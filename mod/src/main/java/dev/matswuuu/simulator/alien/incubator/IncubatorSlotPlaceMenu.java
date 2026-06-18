package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.DropDownListSelectEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.stream.Collectors;

public class IncubatorSlotPlaceMenu extends AbstractMenu {

    private static final V3 ITEM_SIZE = new V3(68, 68);
    private static final int COLUMNS = 9;
    private static final int ROWS = 3;

    private final Text emptyTextElement;
    private final LazyVerticalScrollView<GridLayout> scroll;

    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private int slotId;
    private String selectedCategory;
    private Comparator<GameObject> activeItemComparator;
    private int requestGeneration;

    public IncubatorSlotPlaceMenu() {
        this.emptyTextElement = new Text("Здесь будут Ваши предметы")
                .setScale(1.36)
                .setOriginAndAlign(Relative.CENTER);
        emptyTextElement.setEnabled(false);

        this.scroll = new LazyVerticalScrollView<>(GridLayout.class)
                .setSize(new V3(
                        ITEM_SIZE.getX() * COLUMNS + 8 * (COLUMNS - 1),
                        ITEM_SIZE.getY() * ROWS + 8 * (ROWS - 1)
                ));
        scroll.getHandle()
                .setColor(Palette.GREY_62);
        scroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        scroll.getLayout()
                .setColumns(COLUMNS)
                .setSpacing(ROWS);
        scroll.setHasMoreData(() -> {
            boolean has = hasMoreData();
            scroll.getLoadingElement().setEnabled(has);
            return has;
        });
        scroll.setOnLoadMore(() -> load(getLoadedItemCount(selectedCategory)));

        Map<String, Comparator<GameObject>> filters = new LinkedHashMap<>();
        filters.put(
                "\uE0BB Редкость",
                Comparator.comparingInt(IncubatorSlotPlaceMenu::getRarityOrdinal).reversed()
        );
        filters.put(
                "\uE0BA Редкость",
                Comparator.comparingInt(IncubatorSlotPlaceMenu::getRarityOrdinal)
        );
        DropDownList filterList = new DropDownList(filters.keySet())
                .setSize(new V3(200, 38));
        filterList.registerEvent(DropDownListSelectEvent.class, event -> {
            String name = event.getDropDownElement().getName();
            activeItemComparator = filters.get(name);
            sortItems(selectedCategory);
            renderItems();
        });
        filterList.setSelected(0, true, true);

        Switcher categorySwitcher = new Switcher("Яйца", "Инопланетяне")
                .setSize(new V3(scroll.getSizeX() - 200, 38));
        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            selectCategory(event.getIndex() == 0 ? "egg" : "alien");
        });
        categorySwitcher.setSelectedInstant(0, true);
        double sizeX = categorySwitcher.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));

        HorizontalLayout topLayout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(categorySwitcher, filterList);

        Wrapper scrollWrapper = new Wrapper(scroll);
        scrollWrapper.addChild(emptyTextElement);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, scrollWrapper);

        getRootElement()
                .addChild(layout);
    }

    private boolean hasMoreData() {
        int total = totalCount.getOrDefault(selectedCategory, -1);
        int loaded = getLoadedItemCount(selectedCategory);
        return total == -1 || total > loaded;
    }

    private int getLoadedItemCount(String category) {
        return items.getOrDefault(category, Collections.emptyList()).size();
    }

    private static int getRarityOrdinal(GameObject item) {
        if (!(item instanceof HasRarity)) {
            return 0;
        }
        return ((HasRarity) item).getRarity().ordinal();
    }

    private void sortItems(String category) {
        items.getOrDefault(category, Collections.emptyList()).sort(activeItemComparator);
    }

    private void selectCategory(String category) {
        if (Objects.equals(selectedCategory, category)) {
            return;
        }

        selectedCategory = category;
        requestGeneration++;

        if (scroll.isLoading()) {
            scroll.finishLoading();
        }

        renderItems();
    }

    private void load(int offset) {
        emptyTextElement.setEnabled(false);
        scroll.setEnabled(true);

        String category = selectedCategory;
        int generation = requestGeneration;
        Map<String, Integer> o = new HashMap<>();
        o.put(category, offset);
        MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_INCUBATOR_SLOT_ITEMS_MENU,
                new OpenSlotPlaceMenuPayload(o),
                AlienChannel.RESPONSE_INCUBATOR_SLOT_ITEMS_MENU,
                OpenSlotPlaceMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration || !Objects.equals(category, selectedCategory)) {
                return;
            }

            if (throwable != null) {
                renderItems();
                LoggerUtils.error("Unexpected error while loading items", throwable);
                return;
            }

            int newTotalCount = response.getTotalCount().getOrDefault(category, 0);
            int oldTotalCount = totalCount.getOrDefault(category, 0);
            if (offset > 0 && newTotalCount != oldTotalCount) {
                reset();
                scroll.manualLoading();
                return;
            }

            try {
                this.totalCount.put(category, newTotalCount);
                response.getItems().forEach((key, value) -> {
                    items.computeIfAbsent(key, k -> new ArrayList<>()).addAll(value);
                    sortItems(key);
                });
            } catch (Exception e) {
                e.printStackTrace();
            }



            renderItems();
        });
    }

    private HasRarityElement createElement(GameObject item) {
        HasRarityElement element = new HasRarityElement()
                .setItem((HasRarity) item);
        element.registerEvent(ButtonLeftActionEvent.class, event -> {
            close();
            PlaceSlotOccupantPayload payload = new PlaceSlotOccupantPayload(
                    slotId,
                    ((IdentifiableGameObject) item).getId()
            );
            MessageService.get().sendJson(AlienChannel.PLACE_SLOT_OCCUPANT, payload);
        });
        Tooltip.add(element, () -> Tooltip.update(item));
        return element;
    }

    private void renderItems() {
        sortItems(selectedCategory);
        List<HasRarityElement> elements = items.getOrDefault(selectedCategory, Collections.emptyList()).stream()
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.clearChildren().onBatchReceived(elements);
        updateState();
    }

    private void updateState() {
        scroll.getLoadingElement().setEnabled(hasMoreData());

        boolean empty = getLoadedItemCount(selectedCategory) == 0
                && totalCount.containsKey(selectedCategory)
                && !hasMoreData();
        emptyTextElement.setEnabled(empty);
        scroll.setEnabled(!empty);
    }

    private void reset() {
        items.clear();
        totalCount.clear();
        requestGeneration++;
        scroll.clearChildren();
        scroll.finishLoading();
        scroll.setEnabled(true);
        emptyTextElement.setEnabled(false);
    }

    public void open(String slotDisplayName, int slotId) {
        open();
        reset();
        scroll.manualLoading();
        this.slotId = slotId;
        setHeader(slotDisplayName);
    }

}
