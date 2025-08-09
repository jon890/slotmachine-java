# slotmachine

가중치 기반 랜덤 샘플링을 초고속으로 수행하기 위한 샘플러 패키지와 데모/테스트를 포함한 Gradle(Java 21) 프로젝트입니다.

## 특징

- Walker–Vose Alias Method 기반 `WeightedAliasSampler` (샘플 O(1))
- 비교용 `CdfWeightedSampler` (누적합 + 이진탐색, 샘플 O(log n))
- 데모용 main 클래스들과 JUnit 테스트 제공

## 요구 사항

- Java 21 이상
- Gradle 8.x (Wrapper는 직접 생성 필요: `gradle wrapper`)

## 빌드/테스트

```bash
./gradlew clean build   # 또는 gradle clean build
```

## 데모 실행

컴파일 후 `java -cp`로 직접 실행합니다.

```bash
./gradlew classes
java -cp build/classes/java/main com.slotmachine.demo.AliasDemoMain
java -cp build/classes/java/main com.slotmachine.demo.CdfDemoMain
java -cp build/classes/java/main com.slotmachine.demo.PerformanceCompareMain
```

## 사용 예시

```java
int[] weights = {100, 200, 300};
WeightedAliasSampler sampler = new WeightedAliasSampler(weights);
java.util.random.RandomGenerator rng = new java.util.SplittableRandom(123);
int idx = sampler.sample(rng);
```

## 패키지 구성

- `com.slotmachine.weighted`
  - `WeightedSampler`: 공통 인터페이스
  - `WeightedAliasSampler`: Alias 테이블 방식, 초고속 샘플러
  - `CdfWeightedSampler`: 누적합+이진탐색 샘플러(기준선)
- `com.slotmachine.demo`
  - `AliasDemoMain`, `CdfDemoMain`, `PerformanceCompareMain`

## 주의

- 모든 가중치가 0이면 예외가 발생합니다.
- 음수 가중치는 허용되지 않습니다.
- 멀티스레드에서는 샘플러 인스턴스(불변)는 공유하고 RNG는 스레드별로 분리하세요.
