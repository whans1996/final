---
name: 스트림 API
category: java
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/stream/package-summary.html
prereq: 람다와 함수형 인터페이스, 컬렉션 프레임워크 (List·Set·Map)
---

## summary

스트림은 컬렉션 같은 소스의 원소를 거르기·바꾸기·정렬·모으기 연산의 사슬로 흘려 보내 결과를 만드는 API다. 반복문 대신 원하는 처리 단계를 순서대로 적고, 실제 계산은 마지막 연산을 부를 때 한 번에 일어난다.

## body

## 핵심
- 한 파이프라인은 소스(`list.stream()`), 중간 연산 0개 이상(`filter`·`map`·`sorted`·`limit`), 최종 연산 하나(`toList`·`collect`·`count`·`anyMatch`)로 이루어진다.
- 중간 연산은 새 스트림을 돌려줄 뿐 바로 실행되지 않는다. 최종 연산이 불릴 때 소스를 한 번 훑으며 모든 단계를 함께 처리한다.
- 결과는 언제나 새로 만들어진다. 예제에서 60점 미만을 걸러 낸 뒤에도 `results`에는 다섯 건이 그대로 있고, 거른 결과는 새 리스트 `passed`에만 담긴다.
- 스트림 객체는 일회용이다. 예제의 `lazy`처럼 `findFirst()`까지 부른 스트림에 다른 최종 연산을 또 걸면 예외가 나므로, 다시 셀 일이 있으면 `results.stream()`을 새로 부른다.

## 주의
- 결과 목록은 스트림이 직접 만들게 한다. 바깥에 빈 `ArrayList`를 두고 `forEach`로 채우는 코드는 나중에 병렬 스트림으로 바꾸면 쉽게 깨진다. `toList()`나 `collect(...)`로 받는 편이 좋다.
- `stream.toList()`(Java 16+)는 수정할 수 없는 리스트를 돌려준다. 결과에 원소를 더해야 하는 코드라면 `Collectors.toCollection(ArrayList::new)`로 모은다.

## summary-beginner

스트림은 컨베이어 벨트 위에 물건을 올려 "고르기", "포장하기", "상자에 모으기" 작업대를 차례로 지나가게 하는 방법이에요. 반복문을 직접 짜지 않고 어떤 작업을 할지만 순서대로 적어요.

## summary-junior

`results.stream().filter(...).sorted(...).map(...).toList()`처럼 소스 → 중간 연산 → 최종 연산 순으로 잇는다. 그룹별 집계는 `Collectors.groupingBy`와 하위 컬렉터, 합계는 `mapToInt(...).sum()`, 존재 확인은 `anyMatch`를 쓴다. 중간 연산은 최종 연산 전까지 실행되지 않는다.

## summary-senior

스트림은 연산을 지연시켜 한 번의 순회로 합치고 필요한 만큼만 계산하게 한다. 그 대신 람다가 언제, 몇 번, 어느 스레드에서 실행될지는 보장되지 않으므로, 부수 효과 없는 함수와 리덕션으로 결과를 만드는 규율을 지켜야 한다.

## body-beginner

과일 포장 공장의 컨베이어 벨트를 떠올려 보세요. 사과가 벨트를 타고 "흠집 난 것 골라내기" → "크기순으로 줄 세우기" → "이름표 붙이기" → "상자에 담기" 작업대를 차례로 지나가요. 스트림도 목록을 벨트에 올리고 작업대를 이어 붙여 결과를 만들어요.

예제는 퀴즈 결과 목록으로 이런 작업을 해요.
- `filter`: 60점 이상만 남겨요.
- `sorted`: 점수가 높은 순으로 줄 세워요.
- `map`: "민지:90" 같은 글자로 바꿔요.
- `toList`: 결과를 목록 상자에 담아요.

재미있는 점은 마지막 "상자에 담기"를 하기 전까지 벨트가 움직이지 않는다는 거예요. 예제의 `lazy` 부분을 보면 "아직 아무것도 검사하지 않음"이 먼저 나와요. `findFirst`를 부르는 순간에야 검사가 시작되고, 80점 넘는 첫 결과를 찾자마자 멈춰요.

## 용어
- **소스**: 벨트에 올릴 원소가 나오는 곳이에요. 리스트, 배열 등이 있어요.
- **중간 연산**: `filter`, `map`처럼 다음 작업대로 넘겨주는 작업이에요.
- **최종 연산**: `toList`, `count`처럼 결과를 내고 벨트를 끝내는 작업이에요.
- **지연 실행**: 최종 연산을 부르기 전까지 실제로 아무 일도 하지 않는 성질이에요.
- **람다**: `r -> r.score() >= 60`처럼 화살표로 쓰는 짧은 함수예요.
- **record**: 값을 담는 클래스를 짧게 만드는 문법이에요. 예제의 `QuizResult`예요.

## 언제 보게 되나
- DB에서 읽은 목록을 화면용 응답 목록으로 바꿀 때 `list.stream().map(...).toList()` 모양으로 만나요.
- 카테고리별 개수나 평균을 구하는 통계 코드에서 `Collectors.groupingBy`를 볼 수 있어요.

## body-junior

## 예제로 보는 연산
1. `passed`: `filter` → `sorted` → `map` → `toList`. `sorted`는 비교 함수를 받아 점수 내림차순으로 정렬한다.
2. `avgByCategory`: `groupingBy(분류 함수, 맵 만들기, 하위 컬렉터)`. 분류 기준은 `category`, 맵은 키 순서를 위해 `TreeMap::new`, 각 그룹 값은 `averagingInt`로 계산한 평균이다.
3. `total`: `mapToInt`로 `IntStream`을 만들어 `sum()`한다. 박싱 없이 기본형으로 더한다.
4. `anyFail`: 조건에 맞는 원소를 하나 찾으면 나머지를 보지 않고 끝난다. `findFirst`·`limit`·`allMatch`도 이렇게 일찍 멈출 수 있다.
5. `lazy`: 중간 연산만 붙인 스트림이라 출력이 없다. `findFirst()`가 불리자 첫 원소부터 검사해 "민지"(90점)에서 멈춘다.
6. 같은 `lazy`로 `count()`를 부르면 이미 쓴 스트림이라 `IllegalStateException`이 난다.

## 중간 연산의 두 종류
- 상태 없는 연산(`filter`, `map`)은 원소 하나만 보고 처리한다.
- 상태 있는 연산(`sorted`, `distinct`)은 다른 원소를 알아야 하므로, 결과를 내기 전에 입력 전체를 모을 수 있다. 무한 스트림에 `sorted`를 걸면 끝나지 않는다.

## 주의
- 람다 안에서 `results.add(...)`처럼 지금 흘려 보내는 원본 목록을 건드리지 않는다. `ArrayList` 같은 일반 컬렉션이라면 `ConcurrentModificationException`이 나거나 결과가 틀어질 수 있다.
- 람다 안에서 checked 예외를 던지는 메서드를 부르기 어렵다. 이런 처리가 많다면 for문이 더 단순할 수 있다.

## body-senior

## 지연과 융합
스트림 설계의 출발점은 "할 일을 미리 적어 두고 마지막에 한꺼번에 실행한다"는 것이다. 중간 연산을 미루면 `filter`·`map`을 원소마다 한 번의 순회로 합칠 수 있고, `findFirst`처럼 답이 나오면 바로 멈출 수 있다. 무한 스트림이나 아주 큰 소스를 다룰 수 있는 것도 이 덕분이다. 대가는 실행 시점이 코드 위치와 다르다는 점이다. 예외가 나면 스택 트레이스에 람다 줄과 최종 연산을 부른 줄 사이로 스트림 내부 프레임이 여러 겹 끼어, 반복문보다 따라가기 어렵다.

## 부수 효과와 실행 보장
스트림은 람다가 각 원소에 정확히 몇 번, 어떤 순서로 실행될지 약속하지 않는다. 결과에 영향이 없다고 판단되면 일부 단계를 건너뛸 수도 있다. 예를 들어 크기를 소스에서 바로 알 수 있으면 `count()`가 앞의 `map`을 실행하지 않을 수 있다. 그래서 `peek`이나 `map` 안에 로그 쓰기, 카운터 증가 같은 부수 효과를 두고 그것에 기대면 안 된다. 결과는 `collect`·`reduce`·`toList` 같은 리덕션으로 만들기를 권한다.

## 병렬 스트림
`parallelStream()`은 소스를 나눠 여러 스레드에서 처리한다. 원소 수가 많고 원소당 계산이 무거우며 연산이 상태 없고 결합 법칙을 지킬 때 이득이 있다. `sorted`·`limit`처럼 만남 순서에 묶인 연산이 끼면 이득이 줄어든다. 병렬 스트림은 기본적으로 JVM 공용 `ForkJoinPool`을 쓰므로, 블로킹 I/O를 병렬 스트림에 넣으면 다른 병렬 작업까지 느려질 수 있다.

## 반복문을 고를 때
인덱스가 필요한 처리, 여러 변수를 함께 갱신하는 누적 계산, checked 예외가 섞인 I/O는 for문이 더 읽기 쉽다. 스트림은 "변환과 집계"가 중심일 때 가장 잘 읽힌다.

## example

```java
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

record QuizResult(String member, String category, int score) { }

class StreamDemo {
    public static void main(String[] args) {
        List<QuizResult> results = List.of(
                new QuizResult("민지", "java", 90),
                new QuizResult("준호", "spring", 55),
                new QuizResult("민지", "spring", 70),
                new QuizResult("서연", "java", 40),
                new QuizResult("준호", "java", 85));

        // 소스 → 중간 연산 → 최종 연산
        List<String> passed = results.stream()
                .filter(r -> r.score() >= 60)
                .sorted((a, b) -> Integer.compare(b.score(), a.score()))
                .map(r -> r.member() + ":" + r.score())
                .toList();                                        // 수정 불가 리스트
        System.out.println(passed);                               // [민지:90, 준호:85, 민지:70]

        Map<String, Double> avgByCategory = results.stream()
                .collect(Collectors.groupingBy(QuizResult::category, TreeMap::new,
                        Collectors.averagingInt(QuizResult::score)));
        System.out.println(avgByCategory);                        // {java=71.66..., spring=62.5}

        int total = results.stream().mapToInt(QuizResult::score).sum();   // 기본형 스트림
        boolean anyFail = results.stream().anyMatch(r -> r.score() < 50); // 찾으면 바로 멈춘다
        System.out.println(total + " " + anyFail);                // 340 true

        // 지연 실행: 최종 연산 전에는 filter가 한 번도 돌지 않는다
        Stream<QuizResult> lazy = results.stream().filter(r -> {
            System.out.println("검사 " + r.member());
            return r.score() >= 80;
        });
        System.out.println("아직 아무것도 검사하지 않음");
        System.out.println(lazy.findFirst().orElseThrow().member()); // 검사 민지 → 민지

        try {
            lazy.count();                                         // 이미 쓴 스트림
        } catch (IllegalStateException e) {
            System.out.println("스트림은 한 번만 쓸 수 있다");
        }
    }
}
```
