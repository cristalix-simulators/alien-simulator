package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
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
import org.checkerframework.checker.units.qual.C;

import java.util.*;
import java.util.stream.Collectors;

public class IncubatorSlotPlaceMenu extends AbstractMenu {

    private static final V3 ITEM_SIZE = new V3(68, 68);
    private static final int COLUMNS = 5;
    private static final int ROWS = 4;

    private final LazyVerticalScroll scroll;
    private final Switcher categorySwitcher;

    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private List<String> categoryKeys = new ArrayList<>();
    private int slotId;
    private String selectedCategory;
    private Comparator<GameObject> activeItemComparator;
    private int requestGeneration;

    public IncubatorSlotPlaceMenu() {
        this.scroll = new LazyVerticalScroll()
                .setEmptyText("Здесь будут Ваши предметы")
                .setElementSize(ITEM_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(8);
        scroll.setHasMoreData(this::hasMoreData);
        scroll.setTotalCount(() -> totalCount.getOrDefault(selectedCategory, 0));
        scroll.setLoadedCount(items::size);
        scroll.setLoadMore(this::load);

        Map<String, Comparator<GameObject>> filters = new LinkedHashMap<>();
        filters.put("\uE0BB Редкость", HasRarityElement.RARITY_ASC_COMPARATOR);
        filters.put("\uE0BA Редкость", HasRarityElement.RARITY_DESC_COMPARATOR);
        DropDownList filterList = new DropDownList(filters.keySet())
                .setSize(new V3(scroll.getSizeX(), 38))
                .setIgnoreSelectedElement(true);
        filterList.registerEvent(DropDownListSelectEvent.class, event -> {
            String name = event.getDropDownElement().getName();
            activeItemComparator = filters.get(name);
            renderItems();
        });
        filterList.setSelected(0, true, true);

        this.categorySwitcher = new Switcher("")
                .setSize(new V3(scroll.getSizeX(), 38));
        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            int index = Math.min(event.getIndex(), categoryKeys.size() - 1);
            selectCategory(categoryKeys.get(index));
        });

        VerticalLayout topLayout = new VerticalLayout()
                .setSpacing(10)
                .addChild(categorySwitcher, filterList);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, scroll);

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

    private void selectCategory(String category) {
        if (Objects.equals(selectedCategory, category)) {
            return;
        }

        selectedCategory = category;
        requestGeneration++;
        scroll.finishLoading();

        renderItems();
    }

    private void load(int offset) {
        scroll.prepareLoading();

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

            this.totalCount.putAll(response.getTotalCount());
            response.getItems().forEach((key, value) ->
                    items.computeIfAbsent(key, k -> new ArrayList<>()).addAll(value));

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
        return element;
    }

    private void renderItems() {
        if (activeItemComparator == null) return;
        List<AbstractElement<?>> elements = items.getOrDefault(selectedCategory, Collections.emptyList()).stream()
                .sorted(activeItemComparator)
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.renderLoadedChildren(elements);
        updateState();
    }

    private void updateState() {
        boolean hasMoreData = hasMoreData();

        boolean empty = getLoadedItemCount(selectedCategory) == 0
                && totalCount.containsKey(selectedCategory)
                && !hasMoreData;
        scroll.updateLazyState(hasMoreData, empty);
    }

    private void reset() {
        items.clear();
        totalCount.clear();
        requestGeneration++;
        scroll.reset();
    }

    public void open(Set<String> categories,
                     String slotDisplayName,
                     int slotId) {
        this.categoryKeys = new ArrayList<>(categories);
        categorySwitcher.setNames(categories.stream()
                .map(this::categoryLabel)
                .collect(Collectors.toList()));
        categorySwitcher.setSelectedInstant(0, true);
        double sizeX = scroll.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));
        categorySwitcher.setEnabled(categories.size() > 1);

        open();
        reset();
        scroll.manualLoading();
        this.slotId = slotId;
        setHeader(slotDisplayName);
    }

    private String categoryLabel(String category) {
        if ("egg".equals(category)) {
            return "Яйца";
        }
        if ("alien".equals(category)) {
            return "Пришельцы";
        }
        return category;
    }

}
