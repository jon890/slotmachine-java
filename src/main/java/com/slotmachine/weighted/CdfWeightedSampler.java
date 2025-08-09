package com.slotmachine.weighted;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * 누적합(CDF) 기반 가중치 샘플러.
 *
 * <p>
 * 구성 O(n): prefix[i] = \sum_{k<=i} w_k 를 계산하고 total = prefix[n-1].
 * </p>
 * <p>
 * 샘플 O(log n): r ~ Uniform{0..total-1}를 뽑고, lower_bound(prefix, r)로 인덱스를 찾는다.
 * </p>
 * <p>
 * 올바름은 r가 균등 분포로 각 구간 [prefix[i-1], prefix[i])에 들어갈 확률이
 * (prefix[i]-prefix[i-1]) / total = w_i / sum(w)와 같음에서 자명하다.
 * </p>
 */
public final class CdfWeightedSampler implements WeightedSampler {
    private final int size;
    private final long[] prefixSumsInclusive;
    private final long totalWeight;

    public CdfWeightedSampler(int[] weights) {
        Objects.requireNonNull(weights, "weights");
        if (weights.length == 0) {
            throw new IllegalArgumentException("weights is empty");
        }
        this.size = weights.length;
        this.prefixSumsInclusive = new long[size];

        long sum = 0L;
        for (int i = 0; i < size; i++) {
            int w = weights[i];
            if (w < 0) {
                throw new IllegalArgumentException("negative weight");
            }
            sum += w;
            prefixSumsInclusive[i] = sum;
        }
        if (sum == 0L) {
            throw new IllegalArgumentException("all zero weights");
        }
        this.totalWeight = sum;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public int sample(RandomGenerator rng) {
        long r = rng.nextLong(totalWeight); // 0..totalWeight-1
        // 이진탐색 (lower_bound)
        int lo = 0, hi = size - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (r < prefixSumsInclusive[mid]) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return lo;
    }
}
