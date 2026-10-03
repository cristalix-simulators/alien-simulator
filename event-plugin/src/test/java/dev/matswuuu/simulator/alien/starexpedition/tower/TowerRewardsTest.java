package dev.matswuuu.simulator.alien.starexpedition.tower;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TowerRewardsTest {

    @Test
    @DisplayName("a zero percent penalty wipes the score entirely")
    void zeroPercentKeepsNothing() {
        assertEquals(0, TowerRewards.keptPoints(1000, 0));
    }

    @Test
    @DisplayName("a hundred percent penalty leaves the score untouched")
    void fullPercentKeepsEverything() {
        assertEquals(1000, TowerRewards.keptPoints(1000, 100));
    }

    @Test
    @DisplayName("a player who has scored nothing is unaffected")
    void zeroPointsStayZero() {
        assertEquals(0, TowerRewards.keptPoints(0, 50));
    }

    @ParameterizedTest(name = "{0} points at {1}% keeps {2}")
    @CsvSource({
            "1000, 50, 500",
            "999,  50, 500",   // 499.5 rounds up
            "997,  50, 499",   // 498.5 rounds up too
            "10,   33, 3",     // 3.3 rounds to 3
            "10,   35, 4",     // 3.5 rounds up
            "7,    100, 7",
            "1000, 150, 1000", // upper clamp: never awards more than the player had
            "1000, -10, 0",    // lower clamp: never hands out a negative score
    })
    @DisplayName("the haircut is proportional, rounds half up, and clamps to the score")
    void proportionalRounding(int points, int percent, int expected) {
        assertEquals(expected, TowerRewards.keptPoints(points, percent));
    }
}
