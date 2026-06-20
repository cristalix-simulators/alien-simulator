package dev.matswuuu.simulator.alien.visual.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

public class DonateButtonManager {

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;

    public DonateButtonManager(VisualObjectService visualObjectService,
                               SimulatorWorldService worldService,
                               ConfigSupplier<DonateButtonConfig> donateButtonConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        init(donateButtonConfig.get());
    }

    private void init(DonateButtonConfig donateButtonConfig) {
        for (DonateButtonDefinition button : donateButtonConfig.getButtons()) {
            Location location = worldService.requireLocation(button.getLocation());
            DonateButton donateButton = new DonateButton(location);
            donateButton.setLocationAndRotation(location);
            donateButton.setPrice(button.getPrice());
            donateButton.setDiscount(button.getDiscount());
            donateButton.setSize(button.getSize());
            donateButton.setPurchaseStateProvider(simulatorPlayer ->
                    simulatorPlayer.getPurchasedDonate().containsKey(button.getDonateItemId()));
            visualObjectService.addVisualObjects(donateButton);
        }
    }

}
