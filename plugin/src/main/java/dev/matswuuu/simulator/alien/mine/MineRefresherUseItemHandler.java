package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.UseItemHandler;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

public class MineRefresherUseItemHandler extends UseItemHandler<AlienSimulatorPlayer, MineRefresher> {

    public MineRefresherUseItemHandler(SimulatorPlayerService<AlienSimulatorPlayer> playerService) {
        super(playerService);
    }

    @Override
    protected BigNumber onUseItem(AlienSimulatorPlayer simulatorPlayer,
                                  MineRefresher mineRefresher,
                                  BigNumber quantity) {
        return new BigNumber(1);
    }

}
