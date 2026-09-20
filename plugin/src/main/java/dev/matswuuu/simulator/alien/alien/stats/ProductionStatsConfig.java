package dev.matswuuu.simulator.alien.alien.stats;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class ProductionStatsConfig {

    @NotEmpty
    private Map<String, Duration> periods = defaultPeriods();

    @Positive
    private long cacheTtlSeconds = 2;
    @Positive
    private long persistIntervalSeconds = 60;
    @NotBlank
    private String mongoCollection = "alien_production_stats";

    private static Map<String, Duration> defaultPeriods() {
        Map<String, Duration> periods = new LinkedHashMap<>();
        periods.put("per-minute", Duration.ofMinutes(1));
        periods.put("per-hour", Duration.ofHours(1));
        periods.put("per-day", Duration.ofDays(1));
        return periods;
    }

    public static ProductionStatsConfig defaults() {
        return new ProductionStatsConfig();
    }
}
