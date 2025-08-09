package com.slotmachine.weighted;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.*;

public class WeightedAliasSamplerTest {

    @Test
    void distributionRoughlyMatchesWeights() {
        int[] weights = { 100, 200, 300 };
        WeightedAliasSampler sampler = new WeightedAliasSampler(weights);
        long n = 1_000_000L; // 테스트 시간 고려
        long[] counts = new long[weights.length];
        RandomGenerator rng = new SplittableRandom(123);

        for (long i = 0; i < n; i++) {
            counts[sampler.sample(rng)]++;
        }

        double total = n;
        double[] expected = { 1.0 / 6, 2.0 / 6, 3.0 / 6 };
        double tolerance = 0.006; // ±0.6%p
        for (int i = 0; i < counts.length; i++) {
            double p = counts[i] / total;
            assertEquals(expected[i], p, tolerance, "prob mismatch at " + i);
        }
    }

    @Test
    void throwsOnAllZeroWeights() {
        int[] weights = { 0, 0, 0 };
        Executable e = () -> new WeightedAliasSampler(weights);
        assertThrows(IllegalArgumentException.class, e);
    }

    @Test
    void throwsOnNegativeWeight() {
        int[] weights = { 1, -1, 2 };
        Executable e = () -> new WeightedAliasSampler(weights);
        assertThrows(IllegalArgumentException.class, e);
    }
}
