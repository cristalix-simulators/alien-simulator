package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.event.player.StatisticsKey;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

@UtilityClass
public class AlienStatisticsKey {

    public static final StatisticsKey ORE_MINED =
            new StatisticsKey("ore-mined", SimulatorI18n.of(AlienI18n.STATISTICS_ORE_MINED), BigNumber::getFormattedWithDots);
    public static final StatisticsKey EGG_RESCUED =
            new StatisticsKey("egg-rescued", SimulatorI18n.of(AlienI18n.STATISTICS_EGG_RESCUED), BigNumber::getFormattedWithDots);
    public static final StatisticsKey KILLED_PLAYERS =
            new StatisticsKey("killed-players", SimulatorI18n.of(AlienI18n.STATISTICS_KILLED_PLAYERS), BigNumber::getFormattedWithDots);
    public static final StatisticsKey KILLED_ALIENS =
            new StatisticsKey("killed-aliens", SimulatorI18n.of(AlienI18n.STATISTICS_KILLED_ALIENS), BigNumber::getFormattedWithDots);
    public static final StatisticsKey DAMAGE_DEALT =
            new StatisticsKey("damage-dealt", SimulatorI18n.of(AlienI18n.STATISTICS_DAMAGE_DEALT), BigNumber::getFormattedWithDots);
    public static final StatisticsKey DAMAGE_RECEIVED =
            new StatisticsKey("damage-received", SimulatorI18n.of(AlienI18n.STATISTICS_DAMAGE_RECEIVED), BigNumber::getFormattedWithDots);

}
