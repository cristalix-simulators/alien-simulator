package dev.matswuuu.simulator.alien.alien.stats;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;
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

    public BigNumber getForPeriod(ProductionStatsConfig config, String periodName) {
        Long seconds = config.getPeriods().get(periodName);
        if (seconds == null) {
            throw new IllegalArgumentException("Unknown production period '%s'. Available: %s"
                    .formatted(periodName, config.getPeriods().keySet()));
        }
        return perSecond.copy().multiply(seconds.doubleValue());
    }

    public Map<String, BigNumber> getByPeriod(ProductionStatsConfig config) {
        Map<String, BigNumber> result = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : config.getPeriods().entrySet()) {
            result.put(entry.getKey(), perSecond.copy().multiply(entry.getValue().doubleValue()));
        }
        return result;
    }
}
