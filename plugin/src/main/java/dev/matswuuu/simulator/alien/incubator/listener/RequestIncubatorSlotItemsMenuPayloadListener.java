package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.OpenSlotPlaceMenuPayload;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class RequestIncubatorSlotItemsMenuPayloadListener
        implements PayloadListener<OpenSlotPlaceMenuPayload> {

    private static final String EGG_CATEGORY = "egg";
    private static final String ALIEN_CATEGORY = "alien";
    private static final int PAGE_SIZE = 50;

    private final MessageService messageService;

    public RequestIncubatorSlotItemsMenuPayloadListener(MessageService messageService) {
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.REQUEST_INCUBATOR_SLOT_ITEMS_MENU;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull OpenSlotPlaceMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Map.Entry<String, Integer> request = getRequestedCategory(payload);

        String category = request.getKey();
        int offset = Math.max(request.getValue() == null ? 0 : request.getValue(), 0);
        var categoryItems = getCategoryItems(simulatorPlayer, category);

        OpenSlotPlaceMenuPayload response = new OpenSlotPlaceMenuPayload();
        response.setTotalCount(Map.of(
                EGG_CATEGORY, getCategoryItems(simulatorPlayer, EGG_CATEGORY).size(),
                ALIEN_CATEGORY, getCategoryItems(simulatorPlayer, ALIEN_CATEGORY).size()
        ));
        response.setItems(Map.of(category, getPage(categoryItems, offset)));

        messageService.send(player, AlienChannel.RESPONSE_INCUBATOR_SLOT_ITEMS_MENU, response);
    }

    private Map.Entry<String, Integer> getRequestedCategory(OpenSlotPlaceMenuPayload payload) {
        Map<String, Integer> offset = payload.getOffset();
        if (offset == null || offset.isEmpty()) {
            return Map.entry(EGG_CATEGORY, 0);
        }
        return offset.entrySet().iterator().next();
    }

    private List<? extends GameObject> getCategoryItems(AlienSimulatorPlayer simulatorPlayer, String category) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        return switch (category) {
            case EGG_CATEGORY -> playerInventory.getItems(GameEgg.class);
            case ALIEN_CATEGORY -> playerInventory.getItems(Alien.class);
            default -> Collections.emptyList();
        };
    }

    private List<? extends GameObject> getPage(List<? extends GameObject> items, int offset) {
        if (offset >= items.size()) {
            return Collections.emptyList();
        }

        int toIndex = Math.min(offset + PAGE_SIZE, items.size());
        return items.subList(offset, toIndex);
    }

}
