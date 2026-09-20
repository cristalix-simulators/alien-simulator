package dev.matswuuu.simulator.alien.alien.stats;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

public class ProductionStatsConfigTest {

    @Test
    public void deserializesPeriodsFromYamlShape() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ProductionStatsConfig config = mapper.readValue(
                "{\"periods\":[\"PT1M\",\"PT1H\",\"P1D\"],"
                + "\"cacheTtlSeconds\":2,\"persistIntervalSeconds\":60,"
                + "\"mongoCollection\":\"alien_production_stats\"}",
                ProductionStatsConfig.class);
        assertEquals(Set.of(Duration.ofMinutes(1), Duration.ofHours(1), Duration.ofDays(1)),
                config.getPeriods());
        assertEquals(2L, config.getCacheTtlSeconds());
        assertEquals(60L, config.getPersistIntervalSeconds());
        assertEquals("alien_production_stats", config.getMongoCollection());
    }

    @Test
    public void deserializesLegacyNumericSecondsPeriods() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        ProductionStatsConfig config = mapper.readValue(
                "{\"periods\":[60,3600,86400],"
                + "\"cacheTtlSeconds\":2,\"persistIntervalSeconds\":60,"
                + "\"mongoCollection\":\"alien_production_stats\"}",
                ProductionStatsConfig.class);
        assertEquals(Set.of(Duration.ofMinutes(1), Duration.ofHours(1), Duration.ofDays(1)),
                config.getPeriods());
    }

    @Test
    public void defaultPeriodsContainMinuteHourDay() {
        ProductionStatsConfig config = ProductionStatsConfig.defaults();
        assertEquals(Set.of(Duration.ofMinutes(1), Duration.ofHours(1), Duration.ofDays(1)),
                config.getPeriods());
    }
}
