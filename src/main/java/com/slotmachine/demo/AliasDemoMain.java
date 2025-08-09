package com.slotmachine.demo;

import com.slotmachine.weighted.WeightedAliasSampler;
import java.util.random.RandomGenerator;
import java.util.SplittableRandom;

public class AliasDemoMain {
    public static void main(String[] args) {
        long n = (args.length > 0) ? Long.parseLong(args[0]) : 6_000_000L;
        int[] weights = { 100, 200, 300 };
        WeightedAliasSampler sampler = new WeightedAliasSampler(weights);
        RandomGenerator rng = new SplittableRandom(123);

        long[] counts = new long[weights.length];
        for (long i = 0; i < n; i++) {
            int idx = sampler.sample(rng);
            counts[idx]++;
        }

        for (int i = 0; i < counts.length; i++) {
            double pct = 100.0 * counts[i] / n;
            System.out.printf("i=%d count=%d (%.4f%%)%n", i, counts[i], pct);
        }
    }
}
