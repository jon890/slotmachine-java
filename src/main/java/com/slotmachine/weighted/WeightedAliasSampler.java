package com.slotmachine.weighted;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Walker–Vose Alias Method 기반 가중치 샘플러.
 *
 * <p>
 * 목표: 가중치 벡터 w를 확률 p_i = w_i / sum(w)로 정규화했을 때,
 * 독립 샘플링을 상수 시간 O(1)에 수행한다.
 * </p>
 *
 * <h2>구성(Preprocess) O(n)</h2>
 * <ol>
 * <li>q_i = p_i * n을 계산하여 기대 개수(열 단위)를 만든다.</li>
 * <li>q_i &lt; 1인 인덱스를 small, q_i &gt;= 1인 인덱스를 large에 넣는다.</li>
 * <li>small에서 s, large에서 l을 꺼내서
 * <ul>
 * <li>prob[s] = q_s, alias[s] = l 로 설정(열 s를 i=s의 주 확률 prob[s]와 대체 인덱스 l로
 * 저장)</li>
 * <li>q_l = q_l - (1 - q_s) 로 갱신하고, q_l이 1보다 작아지면 small에, 아니면 large에 재삽입</li>
 * </ul>
 * </li>
 * <li>남은 항목은 prob=1로 채운다.</li>
 * </ol>
 *
 * <h2>샘플링 O(1)</h2>
 * <ol>
 * <li>열 c를 균등하게 선택: c ~ Uniform{0..n-1}</li>
 * <li>u ~ Uniform(0,1)일 때, u &lt; prob[c]면 c, 아니면 alias[c]를 반환</li>
 * </ol>
 *
 * <h2>올바름 스케치</h2>
 * 각 열은 길이 1의 확률 막대이며, 열 c는 (c, prob[c])를 i=c에, (c, 1-prob[c])를 i=alias[c]에
 * 할당한다.
 * 전체 n개의 열에서 i로 흘러가는 확률 질량의 총합은 \sum_c mass(c,i) / n 이고,
 * 구성 과정은 q의 보존(질량 보존)을 보장하므로 결과 확률은 원래 p_i와 동일해진다.
 *
 * <h2>구현 메모</h2>
 * - 분기 예측과 FP 연산을 줄이기 위해 double 비교 대신 31비트 정수 임계치 비교를 사용한다.
 * - p=1.0 근처에서 임계값 오버플로우가 발생하지 않도록 [0, 2^31-1]로 안전하게 클램프한다.
 * - 내부 배열은 불변이므로 멀티스레드에서 공유 가능. RNG는 스레드별로 분리할 것.
 */
public final class WeightedAliasSampler implements WeightedSampler {
    private final int size;
    private final int[] aliasIndexByBucket;
    private final float[] keepProbabilityByBucket; // 0..1
    private final int[] keepThreshold31ByBucket; // 0..2^31-1 (정수 비교용)

    public WeightedAliasSampler(int[] weights) {
        Objects.requireNonNull(weights, "weights");
        if (weights.length == 0) {
            throw new IllegalArgumentException("weights is empty");
        }
        this.size = weights.length;
        this.aliasIndexByBucket = new int[size];
        this.keepProbabilityByBucket = new float[size];
        this.keepThreshold31ByBucket = new int[size];

        long total = 0L;
        for (int w : weights) {
            if (w < 0) {
                throw new IllegalArgumentException("negative weight");
            }
            total += w;
        }
        if (total == 0L) {
            throw new IllegalArgumentException("all zero weights");
        }

        // alias를 자기 자신으로 초기화 (안전)
        for (int i = 0; i < size; i++) {
            aliasIndexByBucket[i] = i;
        }

        double[] scaled = new double[size];
        ArrayDeque<Integer> small = new ArrayDeque<>();
        ArrayDeque<Integer> large = new ArrayDeque<>();

        for (int i = 0; i < size; i++) {
            double p = ((double) weights[i]) * size / (double) total;
            scaled[i] = p;
            if (p < 1.0)
                small.add(i);
            else
                large.add(i);
        }

        while (!small.isEmpty() && !large.isEmpty()) {
            int s = small.removeLast();
            int l = large.removeLast();
            keepProbabilityByBucket[s] = (float) scaled[s];
            aliasIndexByBucket[s] = l;
            scaled[l] = (scaled[l] + scaled[s]) - 1.0;
            if (scaled[l] < 1.0)
                small.add(l);
            else
                large.add(l);
        }
        while (!large.isEmpty())
            keepProbabilityByBucket[large.removeLast()] = 1.0f;
        while (!small.isEmpty())
            keepProbabilityByBucket[small.removeLast()] = 1.0f;

        // 임계값을 0..(2^31-1)로 안전하게 클램프
        final long max31 = 0x7FFF_FFFFL; // 2^31 - 1
        final long scale = 0x8000_0000L; // 2^31
        for (int i = 0; i < size; i++) {
            float p = keepProbabilityByBucket[i];
            final int threshold;
            if (p <= 0f) {
                threshold = 0;
            } else if (p >= 1f) {
                threshold = (int) max31; // 2147483647
            } else {
                long t = (long) (p * scale); // 0..(2^31-1) 범위 내
                if (t > max31)
                    t = max31;
                threshold = (int) t;
            }
            keepThreshold31ByBucket[i] = threshold;
        }
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public int sample(RandomGenerator rng) {
        int bucket = rng.nextInt(size);
        int r = rng.nextInt() >>> 1; // 0..2^31-1
        return (r < keepThreshold31ByBucket[bucket]) ? bucket : aliasIndexByBucket[bucket];
    }

    /** 검증/디버깅용 double 비교 버전 */
    public int sampleDouble(RandomGenerator rng) {
        int bucket = rng.nextInt(size);
        return (rng.nextDouble() < keepProbabilityByBucket[bucket]) ? bucket : aliasIndexByBucket[bucket];
    }
}
