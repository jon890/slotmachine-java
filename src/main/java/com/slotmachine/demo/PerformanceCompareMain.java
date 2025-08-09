package com.slotmachine.demo;

import com.slotmachine.weighted.CdfWeightedSampler;
import com.slotmachine.weighted.WeightedAliasSampler;
import com.slotmachine.weighted.WeightedSampler;
import java.util.random.RandomGenerator;
import java.util.SplittableRandom;

public class PerformanceCompareMain {
    public static void main(String[] args) {
        long n = (args.length > 0) ? Long.parseLong(args[0]) : 50_000_000L;
        int[] weights = { 100, 200, 300, 400, 500, 600, 700 };
        RandomGenerator rng1 = new SplittableRandom(42);
        RandomGenerator rng2 = new SplittableRandom(42);

        WeightedSampler alias = new WeightedAliasSampler(weights);
        WeightedSampler cdf = new CdfWeightedSampler(weights);

        // Warmup
        for (int i = 0; i < 2_000_000; i++)
            alias.sample(rng1);
        for (int i = 0; i < 2_000_000; i++)
            cdf.sample(rng2);

        long t1 = System.nanoTime();
        long s1 = 0;
        for (long i = 0; i < n; i++)
            s1 += alias.sample(rng1);
        long t2 = System.nanoTime();

        long s2 = 0;
        for (long i = 0; i < n; i++)
            s2 += cdf.sample(rng2);
        long t3 = System.nanoTime();

        double aliasMs = (t2 - t1) / 1_000_000.0;
        double cdfMs = (t3 - t2) / 1_000_000.0;
        System.out.printf("Alias: %.1f ms (checksum=%d)\n", aliasMs, s1);
        System.out.printf(" CDF : %.1f ms (checksum=%d)\n", cdfMs, s2);
    }
}
