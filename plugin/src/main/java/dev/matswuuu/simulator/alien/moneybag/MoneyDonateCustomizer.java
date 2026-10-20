package dev.matswuuu.simulator.alien.moneybag;

import dev.matswuuu.simulator.alien.i18n.SimulatorI18n;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.wada.menu.donate.DonateObjectCustomizer;
import dev.matswuuu.wada.menu.donate.data.DonateObject;
import dev.matswuuu.wada.menu.donate.data.item.DonateItemData;
import org.bukkit.entity.Player;

public class MoneyDonateCustomizer implements DonateObjectCustomizer {

    @Override
    public boolean customize(Player player, DonateObject donateObject) {
        if (!(donateObject instanceof DonateItemData itemData)) {
            return false;
        }
        if (!MoneyBagDonateProcessor.IDS.containsKey(donateObject.getKey())) {
            return false;
        }

        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        String description = itemData.getDescription();
        BigNumber value = MoneyBagDonateProcessor.calculate(simulatorPlayer, donateObject.getKey());
        if (description.startsWith("i18n.")) {
            description = SimulatorI18n.of(description, value.getFormatted());
        } else {
            description = description.replace("%money%", value.getFormatted());
        }
        itemData.setDescription(description);

        return true;
    }

}
