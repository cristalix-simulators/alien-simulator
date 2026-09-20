package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Data
@AllArgsConstructor
public class SlotProductionStats {

    private int slotId;
    private String worldId;
    private UUID alienId;
    private String alienName;
    private int tier;
    private BigNumber perSecond;

    public BigNumber getForPeriod(Duration period) {
        Objects.requireNonNull(period, "period");
        return perSecond.copy().multiply(period.getSeconds());
    }

    public Map<String, BigNumber> getByPeriod(ProductionStatsConfig config) {
        Map<String, BigNumber> result = new LinkedHashMap<>();
        for (Map.Entry<String, Duration> entry : config.getPeriods().entrySet()) {
            result.put(entry.getKey(), getForPeriod(entry.getValue()));
        }
        return result;
    }
}
