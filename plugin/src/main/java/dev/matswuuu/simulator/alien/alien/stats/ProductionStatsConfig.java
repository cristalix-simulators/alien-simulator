package dev.matswuuu.simulator.alien.alien.stats;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Set;

@Data
public class ProductionStatsConfig {

    @NotEmpty
    private Set<@NotNull Duration> periods = defaultPeriods();

    @Positive
    private long cacheTtlSeconds = 30;
    @Positive
    private long persistIntervalSeconds = 60;
    @NotBlank
    private String mongoCollection = "alien_production_stats";

    private static Set<Duration> defaultPeriods() {
        Set<Duration> periods = new LinkedHashSet<>();
        periods.add(Duration.ofMinutes(1));
        periods.add(Duration.ofHours(1));
        periods.add(Duration.ofDays(1));
        return periods;
    }

    public static ProductionStatsConfig defaults() {
        return new ProductionStatsConfig();
    }
}
