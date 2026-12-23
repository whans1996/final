---
name: 이분 탐색
category: cs
difficulty: JUNIOR
reference: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Arrays.html
prereq: 배열과 리스트 (ArrayList·LinkedList), 시간 복잡도 (Big-O)
---

## summary

이분 탐색은 정렬된 배열에서 가운데 값과 비교해 찾는 범위를 매번 절반으로 줄이는 탐색이다. 원소가 n개여도 약 log n번만 비교하면 끝난다. 정렬되어 있어야 한다는 전제가 핵심이다.

## body

## 핵심
- 범위 `[low, high]`의 가운데 `mid`를 보고, 찾는 값이 더 작으면 왼쪽, 크면 오른쪽 절반만 남긴다.
- 시간은 O(log n)이다. 100만 개도 20번 안쪽이면 끝난다.
- 가운데를 `Math.floor((low + high) / 2)`로 구한다. 자바 같은 고정 크기 정수에서는 `low + (high - low) / 2`가 넘침을 막는다.
- 값 하나 찾기뿐 아니라 "조건이 처음 참이 되는 위치"를 찾는 데도 쓴다.

## 주의
- 정렬되지 않은 배열에 쓰면 답이 틀린다. 정렬 비용(n log n)까지 계산해 선형 탐색보다 이득인지 본다.
- 경계 조건(`<` 와 `<=`, `mid + 1` 과 `mid`)이 어긋나면 무한 반복하거나 한 칸을 놓친다.

## summary-beginner

숫자 맞히기 게임과 같아요. 1~100 중 상대가 고른 숫자를 맞힐 때 "50?" 하고 물으면 높은지 낮은지 알려 줘서 범위가 반으로 줄어요. 이 방법으로 7번 안에 맞힐 수 있어요.

## summary-junior

정렬된 배열에서 `low`·`high` 범위의 가운데를 비교해 절반을 버린다. O(log n)이다. 경계 조건을 틀리기 쉬우니 `while (low <= high)`와 `mid ± 1` 규칙을 하나로 정해 쓰고, 자바는 `Arrays.binarySearch`를 쓴다.

## summary-senior

이분 탐색은 정렬이 아니라 단조성(어느 지점을 기준으로 거짓에서 참으로 한 번만 바뀐다)에 의존한다. 그래서 답 자체를 탐색하는 매개변수 탐색에도 쓰인다. 구현의 불변식을 한 줄로 정해 두면 경계 오류가 줄어든다.

## body-beginner

1부터 100까지 숫자 중 친구가 고른 것을 맞히는 게임을 해 보세요. 처음부터 1, 2, 3 하고 물으면 오래 걸려요. 가운데인 50을 물으면 "더 커"라는 답에 1~50을 한 번에 버려요. 다음은 75를 묻고, 이렇게 계속 반으로 줄여요.

이분 탐색이 이 방법이에요. 대신 숫자가 순서대로 놓여 있어야 해요. 순서가 뒤죽박죽이면 "더 커" 라는 말로 범위를 줄일 수 없어요.

예제는 정렬된 배열에서 값을 찾고, 없으면 -1을 돌려줘요. 비교한 횟수도 같이 세어서 얼마나 적은지 보여 줘요.

## 용어
- **정렬된 배열**: 작은 값부터 큰 값까지 순서대로 놓인 배열이에요.
- **low·high**: 아직 찾아볼 범위의 양 끝이에요.
- **mid**: 범위의 가운데 칸이에요.
- **O(log n)**: 원소가 두 배가 돼도 비교가 한 번만 늘어나는 빠르기예요.

## 언제 보게 되나
- 정렬된 목록에서 값을 찾거나, 값이 들어갈 자리를 찾을 때 만나요.
- 코딩 테스트에서 "최솟값을 구하라" 같은 문제를 이분 탐색으로 풀 때 만나요.

## body-junior

## 예제로 보는 쓰임
1. `binarySearch`는 `low = 0`, `high = length - 1`로 시작하고, `low <= high`인 동안 `mid`를 비교한다.
2. 같으면 `mid`를 돌려주고, 찾는 값이 작으면 `high = mid - 1`, 크면 `low = mid + 1`로 줄인다. 범위가 비면 -1이다.
3. `lowerBound`는 찾는 값 이상인 첫 위치를 구한다. 같은 값이 여러 개일 때 맨 앞 위치를 알 수 있다.
4. 비교 횟수를 세어 보면 1000개 배열에서도 10번 안팎이다.

## 주의
- 같은 값이 여럿일 때 `binarySearch`가 어느 위치를 돌려줄지는 보장이 없다. 첫 위치가 필요하면 `lowerBound` 방식으로 따로 짠다.
- 자바 `Arrays.binarySearch`는 못 찾으면 삽입 위치를 `-(위치) - 1`로 돌려준다. 음수를 그대로 인덱스로 쓰지 않는다.

## body-senior

## 설계 판단
이분 탐색의 본질은 "버릴 절반을 확신할 수 있는가"다. 정렬된 배열은 그 예이고, 더 일반적으로는 조건이 어느 지점부터 참이 되는 단조 함수라면 어디에나 쓸 수 있다. 이 관점이면 배포 이력에서 처음 문제가 생긴 버전을 찾는 일(`git bisect`)도 같은 구조다.

## 다른 선택지
- **해시 테이블**: 정렬이 필요 없고 값 존재만 확인하면 평균 상수 시간이 더 빠르다.
- **트리 맵**: 삽입·삭제가 섞이면 정렬 배열 유지 비용이 크므로 `TreeMap`이 낫다.
- **선형 탐색**: 원소가 아주 적거나 한 번만 찾을 때는 정렬 비용이 더 크다.

## 위험
- 경계 갱신을 `mid`로 하면 범위가 줄지 않아 무한 반복한다. 불변식(답은 항상 `[low, high]` 안)을 주석으로 남긴다.
- 정수 중간값 계산의 넘침은 큰 배열에서 오래 숨어 있다 터지는 버그다.

## diagram

flowchart LR
  A[범위 설정] --> B{가운데 비교}
  B -->|같다| C[찾음]
  B -->|작다| D[왼쪽 절반]
  B -->|크다| E[오른쪽 절반]
  D --> B
  E --> B

## practice

- 정렬된 목록에서 값을 찾을 때는 직접 짜지 말고 `Arrays.binarySearch` 같은 표준 함수를 쓴다.
- 배포 후 장애가 처음 시작된 커밋은 `git bisect`로 이분 탐색한다.
- 코드 리뷰에서 경계 조건(`<=`, `mid ± 1`)과 정렬 전제가 문서에 적혀 있는지 확인한다.

## interview

- **Q. 이분 탐색의 시간 복잡도와 조건은요?**
  - O(log n)이고 정렬된 데이터여야 한다. 매 단계 범위가 절반이 된다.
- **Q. 같은 값이 여러 개일 때 첫 위치를 찾으려면요?**
  - 찾아도 멈추지 않고 왼쪽 범위를 계속 줄이거나, 찾는 값 이상인 첫 위치를 구하는 방식으로 짠다.
- **Q. 정렬되지 않은 배열에도 쓸 수 있나요?**
  - 그대로는 못 쓴다. 정렬한 뒤 쓰되 정렬 비용을 따져 선형 탐색보다 이득인지 본다.

## example

```js
function binarySearch(sorted, target) {
  let low = 0;
  let high = sorted.length - 1;
  let steps = 0;
  while (low <= high) {
    steps++;
    const mid = Math.floor((low + high) / 2);
    if (sorted[mid] === target) return { index: mid, steps };
    if (sorted[mid] < target) low = mid + 1;
    else high = mid - 1;
  }
  return { index: -1, steps };
}

function lowerBound(sorted, target) {     // target 이상인 첫 위치
  let low = 0;
  let high = sorted.length;
  while (low < high) {
    const mid = Math.floor((low + high) / 2);
    if (sorted[mid] < target) low = mid + 1;
    else high = mid;                      // mid도 답일 수 있어 남긴다
  }
  return low;
}

const nums = [1, 3, 5, 7, 7, 7, 9, 12];
console.log(binarySearch(nums, 9));       // { index: 6, steps: 3 }
console.log(binarySearch(nums, 4));       // { index: -1, steps: 3 }
console.log(lowerBound(nums, 7));         // 3: 첫 7의 위치
console.log(lowerBound(nums, 100));       // 8: 끝에 들어갈 자리

const big = Array.from({ length: 1_000_000 }, (_, i) => i * 2);
console.log(binarySearch(big, 777_776).steps); // 19 안팎
```
