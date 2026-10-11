package dev.matswuuu.simulator.alien.player;

import dev.matswuuu.simulator.event.player.StatisticsKey;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.experimental.UtilityClass;

@UtilityClass
public class AlienStatisticsKey {

    public static final StatisticsKey ORE_MINED =
            new StatisticsKey("ore-mined", "Добыто руды", BigNumber::getFormattedWithDots);
    public static final StatisticsKey EGG_RESCUED =
            new StatisticsKey("egg-rescued", "Спасено яиц", BigNumber::getFormattedWithDots);
    public static final StatisticsKey KILLED_PLAYERS =
            new StatisticsKey("killed-players", "Убито игроков", BigNumber::getFormattedWithDots);
    public static final StatisticsKey KILLED_ALIENS =
            new StatisticsKey("killed-aliens", "Уничтожено пришельцев", BigNumber::getFormattedWithDots);
    public static final StatisticsKey DAMAGE_DEALT =
            new StatisticsKey("damage-dealt", "Нанесено урона", BigNumber::getFormattedWithDots);
    public static final StatisticsKey DAMAGE_RECEIVED =
            new StatisticsKey("damage-received", "Получено урона", BigNumber::getFormattedWithDots);

}
