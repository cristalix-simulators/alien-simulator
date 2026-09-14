package dev.matswuuu.simulator.alien.donate;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

public class MoneyDonateCustomizer implements DonateObjectCustomizer {

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (donateObject instanceof DonateItemData itemData) {
            String description = itemData.getDescription();

            boolean replaced = description.contains("%money%");
            description = description.replace("%money%", "0");
            itemData.setDescription(description);

            return replaced;
        }

        return false;
    }

}
