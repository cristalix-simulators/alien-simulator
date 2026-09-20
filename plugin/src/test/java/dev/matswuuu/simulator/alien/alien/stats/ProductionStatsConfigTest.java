package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

public class ProductionStatsConfigTest {

    @Test
    public void deserializesPeriodsFromYamlShape() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ProductionStatsConfig config = mapper.readValue(
                "{\"periods\":{\"per-minute\":\"PT1M\",\"per-hour\":\"PT1H\",\"per-day\":\"P1D\"},"
                + "\"cacheTtlSeconds\":2,\"persistIntervalSeconds\":60,"
                + "\"mongoCollection\":\"alien_production_stats\"}",
                ProductionStatsConfig.class);
        assertEquals(Map.of("per-minute", Duration.ofMinutes(1),
                "per-hour", Duration.ofHours(1),
                "per-day", Duration.ofDays(1)), config.getPeriods());
        assertEquals(2L, config.getCacheTtlSeconds());
        assertEquals(60L, config.getPersistIntervalSeconds());
        assertEquals("alien_production_stats", config.getMongoCollection());
    }

    @Test
    public void deserializesLegacyNumericSecondsPeriods() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ProductionStatsConfig config = mapper.readValue(
                "{\"periods\":{\"per-minute\":60,\"per-hour\":3600,\"per-day\":86400},"
                + "\"cacheTtlSeconds\":2,\"persistIntervalSeconds\":60,"
                + "\"mongoCollection\":\"alien_production_stats\"}",
                ProductionStatsConfig.class);
        assertEquals(Map.of("per-minute", Duration.ofMinutes(1),
                "per-hour", Duration.ofHours(1),
                "per-day", Duration.ofDays(1)), config.getPeriods());
    }

    @Test
    public void defaultPeriodsContainMinuteHourDay() {
        ProductionStatsConfig config = ProductionStatsConfig.defaults();
        assertEquals(Duration.ofMinutes(1), config.getPeriods().get("per-minute"));
        assertEquals(Duration.ofHours(1), config.getPeriods().get("per-hour"));
        assertEquals(Duration.ofDays(1), config.getPeriods().get("per-day"));
    }
}
