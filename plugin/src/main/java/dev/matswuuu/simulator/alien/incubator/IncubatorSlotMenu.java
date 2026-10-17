package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;

import java.util.Set;

public class IncubatorSlotMenu {

    private final DonateService donateService;
    private final MessageService messageService;
    private final AlienService alienService;

    public IncubatorSlotMenu(DonateService donateService,
                             MessageService messageService,
                             AlienService alienService) {
        this.donateService = donateService;
        this.messageService = messageService;
        this.alienService = alienService;
    }

    private boolean openDonateIfNotAvailable(SimulatorPlayer simulatorPlayer, Slot slot) {
        if (slot.isAvailable()
                || simulatorPlayer.hasPerk(AdditionalSlotsDonateProcessor.DONATE_ID)) {
            return false;
        }

        IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
        donateMenu.openItem(AdditionalSlotsDonateProcessor.DONATE_ID, simulatorPlayer.getPlayer());
        return true;
    }

    public void openPlace(AlienSimulatorPlayer simulatorPlayer, Slot slot) {
        if (openDonateIfNotAvailable(simulatorPlayer, slot)) return;
        var payload = new OpenSlotPlaceMenuPayload(
                slot instanceof IncubatorSlot ? Set.of(AlienEgg.TYPE) : Set.of(Alien.TYPE),
                slot.getDisplayName(),
                slot.getWorldId(),
                slot.getSlotId()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_SLOT_PLACE_MENU, payload);
    }

    public void openEggInfo(AlienSimulatorPlayer simulatorPlayer,
                            IncubatorSlot incubatorSlot) {
        if (openDonateIfNotAvailable(simulatorPlayer, incubatorSlot)) return;
        var payload = new OpenSlotInfoMenuPayload(
                incubatorSlot.getDisplayName(),
                incubatorSlot.getSlotId(),
                donateService.getDiscount(simulatorPlayer),
                incubatorSlot.getEgg()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_SLOT_INFO_MENU, payload);
    }

    public void openAlienInfo(AlienSimulatorPlayer simulatorPlayer,
                              Slot slot,
                              Alien alien) {
        if (openDonateIfNotAvailable(simulatorPlayer, slot)) return;
        var payload = new OpenSlotInfoMenuPayload(
                slot.getDisplayName(),
                slot.getSlotId(),
                donateService.getDiscount(simulatorPlayer),
                alien,
                alienService.getEvolutionsRange(alien.getRarity()).getMax()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_SLOT_INFO_MENU, payload);
    }

}
