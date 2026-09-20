package dev.matswuuu.simulator.alien.alien.stats;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class ProductionStatsConfig {

    @NotEmpty
    private Map<String, Long> periods = defaultPeriods();

    @Positive
    private long cacheTtlSeconds = 2;
    @Positive
    private long persistIntervalSeconds = 60;
    @NotBlank
    private String mongoCollection = "alien_production_stats";

    private static Map<String, Long> defaultPeriods() {
        Map<String, Long> periods = new LinkedHashMap<>();
        periods.put("per-minute", 60L);
        periods.put("per-hour", 3600L);
        periods.put("per-day", 86400L);
        return periods;
    }

    public static ProductionStatsConfig defaults() {
        return new ProductionStatsConfig();
    }
}
