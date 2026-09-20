package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Data
@AllArgsConstructor
public class WorldProductionStats {

    private String worldId;
    private BigNumber perSecond;

    public BigNumber getForPeriod(Duration period) {
        Objects.requireNonNull(period, "period");
        return perSecond.copy().multiply(period.getSeconds());
    }

    public Map<Duration, BigNumber> getByPeriod(ProductionStatsConfig config) {
        Map<Duration, BigNumber> result = new LinkedHashMap<>();
        for (Duration period : config.getPeriods()) {
            result.put(period, getForPeriod(period));
        }
        return result;
    }
}
