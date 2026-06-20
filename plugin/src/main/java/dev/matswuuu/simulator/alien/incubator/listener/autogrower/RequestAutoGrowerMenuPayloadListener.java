package dev.matswuuu.simulator.alien.incubator.listener.autogrower;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrower;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerService;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.util.LazyLoadingUtils;
import dev.matswuuu.simulator.game.GameObject;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class RequestAutoGrowerMenuPayloadListener
        implements PayloadListener<OpenAutoGrowerMenuPayload> {

    private static final int PAGE_SIZE = 50;

    private final AutoGrowerService autoGrowerService;
    private final MessageService messageService;

    public RequestAutoGrowerMenuPayloadListener(AutoGrowerService autoGrowerService,
                                                MessageService messageService) {
        this.autoGrowerService = autoGrowerService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.REQUEST_AUTO_GROWER_MENU;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull OpenAutoGrowerMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        String category = payload.getCategory();
        int offset = payload.getOffset();
        List<GameEgg> inputEggs = autoGrower.getInputEggs();
        List<Alien> outputAliens = autoGrower.getOutputAliens();
        List<GameEgg> playerEggs = simulatorPlayer.getInventory().getItems(GameEgg.class);

        List<? extends GameObject> categoryItems = switch (category) {
            case OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY -> inputEggs;
            case OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY -> outputAliens;
            case OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY -> playerEggs;
            default -> throw new IllegalStateException("Unknown category: " + category);
        };

        OpenAutoGrowerMenuPayload response = new OpenAutoGrowerMenuPayload();
        response.setIncubatorSlots(simulatorPlayer.getIncubatorSlots().size());
        response.setGrowingEggsCount(inputEggs.size());
        response.setAliensCount(outputAliens.size());
        response.setMaximumInputEggs(autoGrowerService.getInputEggsLimit());
        response.setTotalCount(Map.of(
                OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY, inputEggs.size(),
                OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY, outputAliens.size(),
                OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY, playerEggs.size()
        ));

        List<? extends GameObject> batch = LazyLoadingUtils.getBatch(categoryItems, PAGE_SIZE, offset);
        response.setItems(Map.of(category, batch));

        messageService.send(player, AlienChannel.RESPONSE_AUTO_GROWER_MENU, response);
    }

}
