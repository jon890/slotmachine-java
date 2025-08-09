package com.slotmachine.weighted;

import java.util.random.RandomGenerator;

/**
 * 가중치 기반 샘플러의 공통 인터페이스.
 *
 * <p>
 * 동일한 가중치 벡터 w에 대해 구현별로 샘플링 복잡도가 다르다:
 * </p>
 * <ul>
 * <li>Alias: 전처리 O(n), 샘플 O(1)</li>
 * <li>CDF: 전처리 O(n), 샘플 O(log n)</li>
 * </ul>
 */
public interface WeightedSampler {
    int size();

    /** RNG에서 무작위값을 소비하여 0..size-1 중 하나를 반환 */
    int sample(RandomGenerator rng);
}
