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
    private Map<String, Long> periods = new LinkedHashMap<>(Map.of(
            "per-minute", 60L,
            "per-hour", 3600L,
            "per-day", 86400L
    ));
    @Positive
    private long cacheTtlSeconds = 2;
    @Positive
    private long persistIntervalSeconds = 60;
    @NotBlank
    private String mongoCollection = "alien_production_stats";

    public static ProductionStatsConfig defaults() {
        return new ProductionStatsConfig();
    }
}
