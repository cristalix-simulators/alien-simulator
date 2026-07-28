package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.incubator.config.IncubatorSlotDefinition;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class IncubatorSlotMenu {

    private final IncubatorService incubatorService;
    private final DonateService donateService;
    private final MessageService messageService;

    public IncubatorSlotMenu(IncubatorService incubatorService,
                             DonateService donateService,
                             MessageService messageService) {
        this.incubatorService = incubatorService;
        this.donateService = donateService;
        this.messageService = messageService;
    }

    public void openPlace(AlienSimulatorPlayer simulatorPlayer,
                          IncubatorSlot incubatorSlot) {
        IncubatorSlotDefinition slotDefinition = incubatorService.getSlotDefinition(incubatorSlot.getId())
                .orElseThrow(() -> new IllegalStateException("Slot not found"));
        var payload = new OpenSlotPlaceMenuPayload(
                slotDefinition.getAllowedPlaceTypes(),
                incubatorSlot.getDisplayName(),
                incubatorSlot.getSlotId()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_INCUBATOR_SLOT_PLACE_MENU, payload);
    }

    public void openEggInfo(AlienSimulatorPlayer simulatorPlayer,
                            IncubatorSlot incubatorSlot) {
        var payload = new OpenSlotInfoMenuPayload(
                incubatorSlot.getDisplayName(),
                incubatorSlot.getSlotId(),
                donateService.getDiscount(simulatorPlayer),
                incubatorSlot.getEgg()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_INCUBATOR_SLOT_INFO_MENU, payload);
    }

    public void openAlienInfo(AlienSimulatorPlayer simulatorPlayer,
                            IncubatorSlot incubatorSlot) {
        var payload = new OpenSlotInfoMenuPayload(
                incubatorSlot.getDisplayName(),
                incubatorSlot.getSlotId(),
                donateService.getDiscount(simulatorPlayer),
                incubatorSlot.getAlien()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_INCUBATOR_SLOT_INFO_MENU, payload);
    }

}
