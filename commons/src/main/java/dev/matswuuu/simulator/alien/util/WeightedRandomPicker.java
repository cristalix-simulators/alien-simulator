package dev.matswuuu.simulator.alien.util;

import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class WeightedRandomPicker<T> {

    private final Map<T, Double> probabilities;
    private final Random random;
    private final double totalProbability;

    public WeightedRandomPicker(Map<T, Double> probabilities) {
        this(probabilities, ThreadLocalRandom.current());
    }

    public WeightedRandomPicker(Map<T, Double> probabilities, Random random) {
        this.probabilities = Objects.requireNonNull(probabilities, "probabilities");
        this.random = Objects.requireNonNull(random, "random");
        this.totalProbability = getTotalProbability(probabilities);
    }

    public T pick() {
        double randomProbability = random.nextDouble() * totalProbability;
        double currentProbability = 0D;
        T lastValue = null;

        for (Map.Entry<T, Double> entry : probabilities.entrySet()) {
            T value = Objects.requireNonNull(entry.getKey(), "probability value");
            double probability = entry.getValue();
            if (probability == 0D) {
                continue;
            }

            currentProbability += probability;
            lastValue = value;

            if (randomProbability < currentProbability) {
                return value;
            }
        }

        return lastValue;
    }

    private double getTotalProbability(Map<T, Double> probabilities) {
        if (probabilities.isEmpty()) {
            throw new IllegalArgumentException("Probabilities map must not be empty");
        }

        double totalProbability = 0D;
        for (Double probability : probabilities.values()) {
            if (probability == null) {
                throw new IllegalArgumentException("Probability must not be null");
            }
            if (Double.isNaN(probability) || Double.isInfinite(probability) || probability < 0D) {
                throw new IllegalArgumentException("Probability must be finite and non-negative");
            }

            totalProbability += probability;
        }

        if (totalProbability <= 0D) {
            throw new IllegalArgumentException("Total probability must be positive");
        }

        return totalProbability;
    }

}
