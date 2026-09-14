package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.UseItemHandler;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerService;

public class MineRefresherUseItemHandler extends UseItemHandler<AlienSimulatorPlayer, MineRefresher> {

    private final OreService oreService;

    public MineRefresherUseItemHandler(SimulatorPlayerService<AlienSimulatorPlayer> playerService,
                                       OreService oreService) {
        super(playerService);
        this.oreService = oreService;
    }

    @Override
    protected BigNumber onUseItem(AlienSimulatorPlayer simulatorPlayer,
                                  MineRefresher mineRefresher,
                                  BigNumber quantity) {
        oreService.refreshMine(simulatorPlayer);
        NotificationService.success(simulatorPlayer, "Шахта успешно обновлена!");
        return new BigNumber(1);
    }

}
