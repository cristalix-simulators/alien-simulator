package dev.matswuuu.simulator.alien.incubator.autoincubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.incubator.AutoIncubatorMenuCategory;
import dev.matswuuu.simulator.alien.incubator.AutoIncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.config.AutoIncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;

import java.util.*;

public class AutoIncubatorSlotMenu {

    private static final int PAGE_SIZE = 50;
    private final AutoIncubatorService autoIncubatorService;
    private final EggHatchingService eggHatchingService;
    private final MessageService messageService;

    public AutoIncubatorSlotMenu(AutoIncubatorService autoIncubatorService,
                                 EggHatchingService eggHatchingService,
                                 MessageService messageService) {
        this.autoIncubatorService = autoIncubatorService;
        this.eggHatchingService = eggHatchingService;
        this.messageService = messageService;

        autoIncubatorService.setSlotChangeListener(this::sendUpdate);

        messageService.registerListener(
                AlienChannel.REQUEST_AUTO_INCUBATOR_MENU, OpenAutoIncubatorMenuPayload.class,
                this::loadItems
        );
        messageService.registerListener(
                AlienChannel.FILL_AUTO_INCUBATOR_EGGS, AutoIncubatorFillEggsPayload.class,
                this::fillEggs
        );
        messageService.registerListener(
                AlienChannel.CLAIM_ALL_AUTO_INCUBATOR_ALIENS, AutoIncubatorClaimAllPayload.class,
                this::claimAliens
        );
        messageService.registerListener(
                AlienChannel.CLAIM_AUTO_INCUBATOR_ALIEN, AutoIncubatorClaimAlienPayload.class,
                this::claimAlien
        );
        messageService.registerListener(
                AlienChannel.UPDATE_AUTO_INCUBATOR, UpdateAutoIncubatorPayload.class,
                this::updateEggs
        );
    }

    public void open(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        AutoIncubatorSlotDefinition definition = autoIncubatorService.requireDefinition(slot);
        OpenAutoIncubatorMenuPayload payload = new OpenAutoIncubatorMenuPayload(
                slot.getSlotId(),
                slot.getDisplayName(),
                autoIncubatorService.isAvailable(simulatorPlayer, slot),
                autoIncubatorService.getRequirementsData(simulatorPlayer, definition),
                definition.getEggsLimit(),
                definition.getAliensLimit()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_AUTO_INCUBATOR_MENU, payload);
        sendUpdate(simulatorPlayer, slot);
    }

    public void loadItems(Player player, OpenAutoIncubatorMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        AutoIncubatorSlot slot = requireSlot(simulatorPlayer, payload.getSlotId());

        List<AlienEgg> inputEggs = slot.getInputEggs();
        List<Alien> outputAliens = slot.getOutputAliens();
        List<AlienEgg> playerEggs = eggHatchingService.filterPlaceableEggs(
                simulatorPlayer.getInventory().getItems(AlienEgg.class), slot.getWorldId());

        Map<String, Integer> totalCount = Map.of(
                AutoIncubatorMenuCategory.INPUT_EGGS, inputEggs.size(),
                AutoIncubatorMenuCategory.OUTPUT_ALIENS, outputAliens.size(),
                AutoIncubatorMenuCategory.PLAYER_EGGS, playerEggs.size()
        );

        Map<String, List<? extends GameObject>> items = new HashMap<>();
        for (var e : payload.getOffset().entrySet()) {
            String category = e.getKey();
            int offset = e.getValue();

            List<? extends GameObject> batch = switch (category) {
                case AutoIncubatorMenuCategory.INPUT_EGGS -> LazyLoadingUtils.getBatch(inputEggs, PAGE_SIZE, offset);
                case AutoIncubatorMenuCategory.OUTPUT_ALIENS -> LazyLoadingUtils.getBatch(outputAliens, PAGE_SIZE, offset);
                case AutoIncubatorMenuCategory.PLAYER_EGGS -> LazyLoadingUtils.getBatch(playerEggs, PAGE_SIZE, offset);
                default -> throw new IllegalStateException("Unknown category: " + category);
            };
            items.put(category, batch);
        }

        OpenAutoIncubatorMenuPayload response = new OpenAutoIncubatorMenuPayload(slot.getSlotId(), totalCount, items);
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.RESPONSE_AUTO_INCUBATOR_MENU, response);
    }

    public void fillEggs(Player player, AutoIncubatorFillEggsPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        AutoIncubatorSlot slot = requireSlot(simulatorPlayer, payload.getSlotId());
        if (!autoIncubatorService.isAvailable(simulatorPlayer, slot)) return;

        autoIncubatorService.fillEggs(simulatorPlayer, slot);
        sendUpdate(simulatorPlayer, slot);
    }

    public void claimAliens(Player player, AutoIncubatorClaimAllPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        AutoIncubatorSlot slot = requireSlot(simulatorPlayer, payload.getSlotId());

        autoIncubatorService.claimAllAliens(simulatorPlayer, slot);
        sendUpdate(simulatorPlayer, slot);
    }

    public void claimAlien(Player player, AutoIncubatorClaimAlienPayload payload) {
        if (payload.getAlienId() == null) return;
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        AutoIncubatorSlot slot = requireSlot(simulatorPlayer, payload.getSlotId());

        if (!autoIncubatorService.claimAlien(simulatorPlayer, slot, payload.getAlienId())) {
            sendUpdate(simulatorPlayer, slot);
        }
    }

    public void updateEggs(Player player, UpdateAutoIncubatorPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        AutoIncubatorSlot slot = requireSlot(simulatorPlayer, payload.getSlotId());
        if (!autoIncubatorService.isAvailable(simulatorPlayer, slot)) return;

        AlienEgg growingEggBefore = slot.getEgg();
        List<UUID> addInputEggs = Objects.requireNonNullElse(payload.getAddInputEggs(), List.of());
        if (!addInputEggs.isEmpty()) {
            autoIncubatorService.addEggs(simulatorPlayer, slot, addInputEggs);
        }

        List<UUID> removeInputEggs = Objects.requireNonNullElse(payload.getRemoveInputEggs(), List.of());
        for (UUID eggId : removeInputEggs) {
            autoIncubatorService.removeEgg(simulatorPlayer, slot, eggId);
        }

        // The client moves eggs optimistically; resync only when an added egg started growing.
        if (growingEggBefore != slot.getEgg()) {
            sendUpdate(simulatorPlayer, slot);
        }
    }

    private void sendUpdate(AlienSimulatorPlayer simulatorPlayer, AutoIncubatorSlot slot) {
        UpdateAutoIncubatorPayload response = new UpdateAutoIncubatorPayload(slot.getSlotId(), slot.getEgg());
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.UPDATE_AUTO_INCUBATOR, response);
    }

    private AutoIncubatorSlot requireSlot(AlienSimulatorPlayer simulatorPlayer, int slotId) {
        return simulatorPlayer.getAutoIncubatorSlot(slotId)
                .orElseThrow(() -> new IllegalStateException("No auto incubator slot found for %s".formatted(slotId)));
    }

}
