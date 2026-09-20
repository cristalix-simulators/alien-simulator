package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

public class ProductionStatsConfigTest {

    @Test
    public void deserializesPeriodsFromYamlShape() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ProductionStatsConfig config = mapper.readValue(
                "{\"periods\":{\"per-minute\":60,\"per-hour\":3600,\"per-day\":86400},"
                + "\"cacheTtlSeconds\":2,\"persistIntervalSeconds\":60,"
                + "\"mongoCollection\":\"alien_production_stats\"}",
                ProductionStatsConfig.class);
        assertEquals(Map.of("per-minute", 60L, "per-hour", 3600L, "per-day", 86400L), config.getPeriods());
        assertEquals(2L, config.getCacheTtlSeconds());
        assertEquals(60L, config.getPersistIntervalSeconds());
        assertEquals("alien_production_stats", config.getMongoCollection());
    }

    @Test
    public void defaultPeriodsContainMinuteHourDay() {
        ProductionStatsConfig config = ProductionStatsConfig.defaults();
        assertEquals(60L, config.getPeriods().get("per-minute"));
        assertEquals(3600L, config.getPeriods().get("per-hour"));
        assertEquals(86400L, config.getPeriods().get("per-day"));
    }
}
