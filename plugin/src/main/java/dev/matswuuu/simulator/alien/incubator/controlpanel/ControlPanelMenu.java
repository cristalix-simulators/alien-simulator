package dev.matswuuu.simulator.alien.incubator.controlpanel;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.alien.stats.AlienProductionStatsService;
import dev.matswuuu.simulator.alien.incubator.*;
import dev.matswuuu.simulator.alien.incubator.config.SlotDefinition;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenuPayload.SlotData;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenuPayload.WorldData;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ControlPanelMenu {

    private static final int PAGE_SIZE = 100;
    private static final Duration PERIOD = Duration.ofMinutes(1);

    private final SimulatorWorldService worldService;
    private final MessageService messageService;
    private final IncubatorService incubatorService;
    private final AlienProductionStatsService productionStatsService;

    public ControlPanelMenu(SimulatorWorldService worldService,
                            MessageService messageService,
                            IncubatorService incubatorService,
                            AlienProductionStatsService productionStatsService) {
        this.worldService = worldService;
        this.messageService = messageService;
        this.incubatorService = incubatorService;
        this.productionStatsService = productionStatsService;

        messageService.registerListener(
                ControlPanelMenuPayload.REQUEST_CONTROL_PANEL_MENU, ControlPanelMenuPayload.class,
                this::loadSlots
        );
    }

    public void open(AlienSimulatorPlayer simulatorPlayer) {
        if (!simulatorPlayer.getPurchasedDonate().containsKey(ControlPanelMenuDonateProcessor.DONATE_ID)) {
            IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
            donateMenu.openItem(ControlPanelMenuDonateProcessor.DONATE_ID, simulatorPlayer.getPlayer());
            return;
        }

        List<WorldData> worlds = worldService.getWorlds().stream()
                .sorted(Comparator.comparingInt(SimulatorWorld::getIndex))
                .map(simulatorWorld -> {
                    String worldId = simulatorWorld.getId();
                    List<Slot> worldSlots = Stream.concat(
                                    simulatorPlayer.getIncubatorSlots().values().stream(),
                                    simulatorPlayer.getFactorySlots().values().stream()
                            )
                            .filter(slot -> worldId.equals(slot.getWorldId()))
                            .toList();
                    int occupiedSlots = (int) worldSlots.stream()
                            .filter(ControlPanelMenu::isOccupied)
                            .count();
                    return new WorldData(
                            worldId,
                            simulatorWorld.getDisplayName(),
                            simulatorWorld.getDescription(),
                            simulatorWorld.getPreviewTexture(),
                            worldService.isAvailable(simulatorPlayer, simulatorWorld),
                            occupiedSlots,
                            worldSlots.size(),
                            BigNumber.format(productionStatsService.getWorldStats(simulatorPlayer, worldId).getForPeriod(PERIOD)),
                            productionStatsService.getWorldTrend(simulatorPlayer, worldId)
                    );
                })
                .collect(Collectors.toList());

        messageService.send(simulatorPlayer.getPlayer(), ControlPanelMenuPayload.OPEN_CONTROL_PANEL_MENU,
                new ControlPanelMenuPayload(worlds));
    }

    public void loadSlots(Player player, ControlPanelMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();

        List<Slot> slots = Stream.concat(
                        simulatorPlayer.getIncubatorSlots().values().stream(),
                        simulatorPlayer.getFactorySlots().values().stream()
                )
                .filter(slot -> worldId.equals(slot.getWorldId()))
                .sorted(Comparator.comparingInt(Slot::getIndex).thenComparing(Slot::getId))
                .toList();

        List<SlotData> batch = LazyLoadingUtils.getBatch(slots, PAGE_SIZE, payload.getOffset()).stream()
                .map(slot -> toSlotData(simulatorPlayer, slot))
                .collect(Collectors.toList());

        messageService.send(player, ControlPanelMenuPayload.RESPONSE_CONTROL_PANEL_MENU,
                new ControlPanelMenuPayload(worldId, slots.size(), batch));
    }

    private static boolean isOccupied(Slot slot) {
        if (slot instanceof IncubatorSlot incubatorSlot) {
            return incubatorSlot.getEgg() != null || incubatorSlot.getAlien() != null;
        } else if (slot instanceof FactorySlot factorySlot) {
            return factorySlot.getAlien() != null;
        }
        return false;
    }

    private SlotData toSlotData(AlienSimulatorPlayer simulatorPlayer, Slot slot) {
        GameObject occupant = null;
        boolean factorySlot = false;
        String productionPerSecond = null;
        int productionTrend = 0;
        if (slot instanceof IncubatorSlot incubatorSlot) {
            occupant = incubatorSlot.getEgg() != null ? incubatorSlot.getEgg() : incubatorSlot.getAlien();
        } else if (slot instanceof FactorySlot factorySlotSlot) {
            occupant = factorySlotSlot.getAlien();
            factorySlot = true;
            if (occupant != null) {
                productionPerSecond = BigNumber.format(
                        productionStatsService.getSlotStats(simulatorPlayer, slot.getSlotId()).getForPeriod(PERIOD));
                productionTrend = productionStatsService.getSlotTrend(simulatorPlayer, slot.getSlotId());
            }
        }

        boolean free = incubatorService.getSlotDefinition(slot.getId())
                .map(SlotDefinition::isFree)
                .orElse(true);
        return new SlotData(
                slot.getSlotId(),
                slot.getIndex(),
                slot.getDisplayName(),
                slot.isAvailable(),
                factorySlot,
                free,
                occupant,
                productionPerSecond,
                productionTrend
        );
    }

}
