package dev.matswuuu.simulator.alien.mine;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.UseItemHandler;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.requirement.RequirementService;

public class MineRefresherUseItemHandler extends UseItemHandler<AlienSimulatorPlayer, MineRefresher> {

    private final OreService oreService;

    public MineRefresherUseItemHandler(SimulatorPlayerService<AlienSimulatorPlayer> playerService,
                                       OreService oreService,
                                       MessageService messageService,
                                       RequirementService requirementService) {
        super(playerService, messageService, requirementService);
        this.oreService = oreService;
    }

    @Override
    protected BigNumber onUseItem(AlienSimulatorPlayer simulatorPlayer,
                                  MineRefresher mineRefresher,
                                  BigNumber quantity) {
        oreService.refreshMine(simulatorPlayer);
        NotificationService.success(simulatorPlayer, SimulatorI18n.of(AlienI18n.MINE_REFRESHED));
        return new BigNumber(1);
    }

}
