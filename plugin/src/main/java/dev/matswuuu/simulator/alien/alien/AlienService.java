package dev.matswuuu.simulator.alien.alien;

import dev.matswuuu.simulator.alien.AlienStat;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.wada.component.tycoonplate.TycoonPlateManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class AlienService {

    public void produceResources() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            produceResources(simulatorPlayer);
        }
    }

    private void produceResources(AlienSimulatorPlayer simulatorPlayer) {
        for (IncubatorSlot incubatorSlot : simulatorPlayer.getIncubatorSlots().values()) {
            Alien alien = incubatorSlot.getAlien();
            if (alien != null) {
                produceResources(simulatorPlayer, alien);
            }
        }
    }

    private void produceResources(AlienSimulatorPlayer simulatorPlayer, Alien alien) {
        BigNumber amount = simulatorPlayer.calculate(alien.getProductionAmount(), AlienStat.PRODUCTION_AMOUNT);
        boolean doubleAmount = simulatorPlayer.getStatValue(AlienStat.DOUBLE_CHANCE)
                .lessThan(ThreadLocalRandom.current().nextDouble());
        if (doubleAmount) {
            amount.multiply(2);
        }

        simulatorPlayer.addResource("ethereum", amount);
    }

    public void sellResources(AlienSimulatorPlayer simulatorPlayer) {
        GameResource resource = simulatorPlayer.getResource("ethereum");
        BigNumber value = resource.getValue();
        if (value.lessThan(new BigNumber(1))) return;

        simulatorPlayer.addResource("money", value);
        value.set(BigNumber.ZERO);
    }

}
