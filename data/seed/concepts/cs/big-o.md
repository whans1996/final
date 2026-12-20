---
name: 시간 복잡도 (Big-O)
category: cs
difficulty: BEGINNER
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayList.html
prereq: 배열과 리스트 (ArrayList·LinkedList)
---

## summary

시간 복잡도는 입력 크기 n이 커질 때 알고리즘이 하는 일의 양이 얼마나 빨리 늘어나는지를 나타낸다. Big-O 표기는 그중 가장 크게 자라는 항만 남겨 O(1), O(log n), O(n), O(n log n), O(n²)처럼 적는다.

## body

## 핵심
- 초 단위 시간이 아니라 입력이 커질 때의 증가 모양을 본다. 컴퓨터가 빨라져도 증가 모양은 변하지 않는다.
- 상수와 낮은 차수는 버린다. `3n + 5`는 O(n), `n² + n`은 O(n²)다.
- 반복문 하나는 보통 O(n), 중첩 반복문은 O(n²), 매번 절반으로 줄이면 O(log n)이다.
- 같은 알고리즘도 최선·평균·최악이 다를 수 있다. 보통 최악을 말한다.

## 주의
- O(1)이 항상 빠른 것은 아니다. 상수가 아주 크면 작은 입력에서 O(n)이 더 빠를 수 있다.
- 공간 복잡도도 있다. 시간을 줄이려고 메모리를 쓰는 선택을 흔히 한다.

## summary-beginner

짐을 옮기는 일에 비유할 수 있어요. 상자 10개를 옮길 때와 1000개를 옮길 때 일이 얼마나 느는지가 시간 복잡도예요. 일이 상자 수만큼 느는지, 상자 수의 제곱만큼 느는지가 중요해요.

## summary-junior

Big-O는 입력 n에 대한 연산 횟수의 증가율이다. 상수·낮은 차수는 버린다. 중첩 반복은 곱하고 순서대로 나열된 반복은 더한다. 해시 조회는 평균 O(1), 정렬된 탐색은 O(log n), 비교 정렬은 O(n log n)이다.

## summary-senior

복잡도는 규모가 커질 때의 병목을 예측하는 도구다. 입력 크기 상한과 허용 시간으로 쓸 수 있는 알고리즘을 역산하고, 상수 비용·메모리·캐시 효과는 측정으로 보완한다. 평균 복잡도의 가정(해시 분포 등)도 함께 본다.

## body-beginner

도서관에서 책 한 권을 찾는다고 해 보세요. 책장을 처음부터 끝까지 훑으면 책이 많을수록 시간이 비례해서 늘어요. 이게 O(n)이에요. 책이 번호순으로 꽂혀 있어서 가운데부터 보고 반씩 줄이면, 책이 두 배가 돼도 한 번만 더 보면 돼요. 이게 O(log n)이에요.

책 모든 쌍을 서로 비교한다면 책이 10배일 때 일은 100배가 돼요. 이게 O(n²)이고, 입력이 크면 금방 못 쓰게 돼요.

예제는 같은 일을 여러 방법으로 하면서 연산 횟수를 세어 증가 모양을 비교해요.

## 용어
- **n**: 입력의 크기예요. 배열의 길이처럼요.
- **O(1)**: 입력이 커져도 일의 양이 같아요.
- **O(n)**: 일의 양이 입력에 비례해요.
- **O(n²)**: 일의 양이 입력의 제곱에 비례해요.
- **최악의 경우**: 가장 일이 많아지는 입력이에요.

## 언제 보게 되나
- 코딩 테스트의 입력 크기 제한에서 어떤 방법을 쓸지 정할 때 만나요.
- 코드 리뷰에서 반복문 안의 반복문이나 느린 조회가 보일 때 만나요.

## body-junior

## 예제로 보는 쓰임
1. `countLinear`는 배열을 한 번 훑는다. 비교 횟수가 n에 비례한다.
2. `countPairs`는 이중 반복이라 n=100이면 약 5000번, n=1000이면 약 50만 번이다. 증가 모양이 제곱임을 보여 준다.
3. `countHalving`은 매번 절반으로 줄이는 반복이라 n이 늘어도 횟수가 거의 안 는다.
4. 중복 확인은 이중 반복(O(n²)) 대신 `Set`을 쓰면 평균 O(n)이다. 같은 결과에 모양이 달라진다.

## 주의
- 중첩 반복 안에서 배열의 `includes`나 `indexOf`를 부르면 반복이 몰래 하나 더 중첩된 것과 같다.
- 입력 크기가 작다고 확신할 수 없는 곳(사용자 입력, 목록 조회)에서는 처음부터 증가 모양을 따진다.

## body-senior

## 설계 판단
복잡도 분석은 성능 문제를 설계 단계에서 걸러 내는 도구다. 허용 시간이 1초이고 입력이 10만이면 O(n²)은 100억 번이라 어렵고, O(n log n)은 충분하다는 식으로 역산한다. 다만 표기는 상수와 메모리 계층을 지우므로 후보를 좁힌 뒤에는 실제 입력으로 측정한다.

## 다른 선택지
- **상각 분석**: 가끔 비싼 연산이 있어도 평균 비용이 낮은 경우(`ArrayList`의 추가)를 설명한다.
- **공간과 시간의 교환**: 캐시나 해시 맵으로 시간을 줄이고 메모리를 쓴다.
- **근사·병렬화**: 정확도나 순서를 양보하면 증가 모양 자체를 바꿀 수 있다.

## 위험
- 평균 복잡도는 입력 분포 가정에 기댄다. 외부 입력이 분포를 깨는 해시 충돌 공격은 최악을 현실로 만든다.
- 데이터베이스 쿼리는 코드 복잡도와 별개로 풀 스캔 여부가 성능을 가른다. 실행 계획을 함께 본다.

## diagram

flowchart LR
  A[O 1] --> B[O log n]
  B --> C[O n]
  C --> D[O n log n]
  D --> E[O n 제곱]
  E --> F[O 2 의 n제곱]

## practice

- 리뷰에서 반복문 안의 `indexOf`·`includes`·DB 호출을 찾아 `Map`·`Set`이나 일괄 조회로 바꾼다.
- 기능 설계 때 예상 데이터 크기의 상한을 적고, 그 크기에서 복잡도가 감당되는지 확인한다.
- 성능 개선은 먼저 측정으로 병목을 찾은 뒤 복잡도를 줄인다.

## interview

- **Q. O(n)과 O(n²)의 차이를 예로 설명해 보세요.**
  - 배열을 한 번 훑으면 O(n), 모든 쌍을 비교하면 O(n²)이다. 입력이 10배면 일은 각각 10배, 100배다.
- **Q. 왜 상수와 낮은 차수를 버리나요?**
  - n이 충분히 커지면 가장 큰 항이 증가 모양을 정하기 때문이다.
- **Q. 최선·평균·최악의 차이는요?**
  - 입력에 따라 일의 양이 달라서다. 퀵 정렬은 평균 O(n log n), 최악 O(n²)이다.

## example

```js
function countLinear(arr, target) {
  let ops = 0;
  for (const x of arr) {
    ops++;
    if (x === target) break;
  }
  return ops;
}

function countPairs(arr) {
  let ops = 0;
  for (let i = 0; i < arr.length; i++) {
    for (let j = i + 1; j < arr.length; j++) ops++;   // 모든 쌍
  }
  return ops;
}

function countHalving(n) {
  let ops = 0;
  while (n > 1) {
    n = Math.floor(n / 2);                           // 매번 절반
    ops++;
  }
  return ops;
}

for (const n of [100, 1000, 10000]) {
  const arr = Array.from({ length: n }, (_, i) => i);
  console.log(n, countLinear(arr, -1), countPairs(arr), countHalving(n));
}
// 100   100   4950      6
// 1000  1000  499500    9
// 10000 10000 49995000  13

function hasDuplicateSlow(arr) {                      // O(n^2)
  return arr.some((x, i) => arr.indexOf(x) !== i);
}
function hasDuplicateFast(arr) {                      // 평균 O(n)
  return new Set(arr).size !== arr.length;
}
console.log(hasDuplicateSlow([1, 2, 3, 2]), hasDuplicateFast([1, 2, 3, 2])); // true true
```
